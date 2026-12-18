package com.petalo.core.health

import com.petalo.core.content.CareMessages
import com.petalo.core.model.AppData
import com.petalo.core.model.Catalog
import com.petalo.core.model.DayLog
import com.petalo.core.model.HealthModules
import com.petalo.core.prediction.CyclePredictor
import com.petalo.core.util.Dates
import java.time.LocalDate

/** Patrón Strategy: cada regla mira los registros y, si hace falta, devuelve una señal. */
fun interface HealthRule {
    fun check(data: AppData, today: LocalDate): HealthSignal?
}

/**
 * Patrón Chain of Responsibility (en cadena): pasa los registros por todas las reglas y
 * junta lo que vale la pena decirle, de lo más urgente a lo informativo.
 *
 * Las reglas siguen guías públicas (NHS, NICE, CDC, ACOG, OMS) y nunca dan diagnósticos ni dosis.
 */
class HealthSignals(
    private val rules: List<HealthRule> = defaultRules(),
) {
    fun evaluate(data: AppData, today: LocalDate): List<HealthSignal> =
        rules.mapNotNull { runCatching { it.check(data, today) }.getOrNull() }
            .sortedByDescending { it.level.ordinal }

    /** Solo lo que pide atención hoy, a partir del registro de un día. */
    fun urgentFor(log: DayLog): List<HealthSignal> = buildList {
        if ("cada_hora" in log.bleeding && "mareo" in log.symptoms) add(URGENT_BLEEDING)
        if (log.headache >= 3 && log.headacheAura && "mareo" in log.symptoms) add(URGENT_HEADACHE)
        if ("dolor_pecho" in log.symptoms) add(URGENT_CHEST)
        if (BloodPressure.category(log) == BpCategory.SEVERE) add(URGENT_BP)
    }

    companion object {
        private val predictor = CyclePredictor()

        val URGENT_BLEEDING = HealthSignal(
            "urgente_sangrado", SignalLevel.URGENT, "🚨",
            "Sangrado fuerte con mareo",
            "Si empapas una toalla o tampón cada hora por varias horas, o te mareas, te falta el aire o te desmayas, busca atención médica hoy mismo.",
            listOf(References.CDC_HMB, References.NHS_HEAVY),
        )
        val URGENT_HEADACHE = HealthSignal(
            "urgente_cabeza", SignalLevel.URGENT, "🚨",
            "Dolor de cabeza fuerte con aura y mareo",
            "Si el dolor llegó de golpe y es muy fuerte, o tienes problemas para hablar, ver o mover un lado del cuerpo, busca atención de emergencia ya.",
            listOf(References.NHS_MIGRAINE),
        )

        val URGENT_CHEST = HealthSignal(
            "urgente_pecho", SignalLevel.URGENT, "🚨",
            "Dolor en el pecho",
            "Si el dolor en el pecho es fuerte, llegó de golpe o te falta el aire, busca atención de emergencia ya. Si es leve y se repite, cuéntaselo a tu médico pronto.",
            listOf(References.NHS_LUPUS, References.OWH_AUTOIMMUNE),
        )

        val URGENT_BP = HealthSignal(
            "urgente_presion", SignalLevel.URGENT, "🚨",
            "Presión muy alta",
            "Anotaste una presión de más de 180/120. Si tienes dolor en el pecho, falta de aire, dolor de espalda, adormecimiento, debilidad, cambios en la vista o dificultad para hablar, ve a emergencias ya. Si no tienes ninguno de esos, llama hoy a tu médico.",
            listOf(References.CDC_BP),
        )

        fun defaultRules(): List<HealthRule> = listOf(
            longPeriod, heavyBleeding, cyclesOutOfRange, noPeriod, spotting, strongPain,
            frequentHeadaches, auraWithEstrogen, menstrualMigraine, discharge, urinary,
            bleedingAfterMenopause, lowMood, contraceptionDue, checkupsDue, pregnancyBleeding, tryingLong,
            autoimmunePattern, pregnancyPressure, highPressure, lowPressure,
        )

        private fun logsSince(data: AppData, from: LocalDate, to: LocalDate) =
            data.logs.values.filter { Dates.inRange(it.localDate, from, to) }

        /** Reglas de más de 7 días (CDC, ACOG). */
        val longPeriod = HealthRule { data, today ->
            val from = today.minusMonths(4)
            // Solo reglas con fecha de fin, para no avisar por una que se olvidó cerrar.
            val long = data.sortedPeriods.filter { !it.startDate.isBefore(from) }.count { p ->
                val end = p.endDate
                end != null && Dates.daysBetween(p.startDate, end) + 1 > 7
            }
            if (long == 0) null else HealthSignal(
                "regla_larga", SignalLevel.CONSULT, "🩸",
                "Reglas de más de 7 días",
                "En los últimos meses tuviste ${if (long == 1) "una regla" else "$long reglas"} de más de 7 días. Las guías recomiendan contárselo a tu médico.",
                listOf(References.CDC_HMB, References.ACOG_AUB),
            )
        }

        /** Sangrado abundante repetido (CDC). */
        val heavyBleeding = HealthRule { data, today ->
            val days = logsSince(data, today.minusDays(90), today).count { log ->
                "cada_hora" in log.bleeding || "coagulos" in log.bleeding || "doble" in log.bleeding
            }
            if (days < 2) null else HealthSignal(
                "sangrado_abundante", SignalLevel.CONSULT, "🔴",
                "Sangrado abundante",
                "Marcaste $days días con coágulos grandes, protección doble o cambios muy seguidos. Eso puede ser sangrado abundante y tiene tratamiento: vale la pena consultarlo.",
                listOf(References.CDC_HMB, References.NICE_HMB),
            )
        }

        /** Ciclos fuera de 21 a 35 días (ACOG), al menos 2 de los últimos 4. */
        val cyclesOutOfRange = HealthRule { data, _ ->
            val recent = predictor.cycles(data).filter { !it.excluded }.takeLast(4)
            val out = recent.count { it.length < 21 || it.length > 35 }
            if (data.settings.tracks(HealthModules.PERI) || out < 2) null else HealthSignal(
                "ciclos_fuera", SignalLevel.CONSULT, "📆",
                "Ciclos muy cortos o muy largos",
                "$out de tus últimos ${recent.size} ciclos duraron menos de 21 o más de 35 días. Lo habitual en adultas es entre 21 y 35: coméntalo en tu próxima cita.",
                listOf(References.ACOG_AUB),
            )
        }

        /** Tres meses sin regla. Con algunos anticonceptivos es esperable. */
        val noPeriod = HealthRule { data, today ->
            val last = data.sortedPeriods.lastOrNull()?.startDate ?: return@HealthRule null
            val days = Dates.daysBetween(last, today)
            if (days < 90 || data.settings.tracks(HealthModules.PERI) || data.settings.isPregnant(today)) return@HealthRule null
            if (data.settings.contraception in Catalog.canStopPeriods) {
                HealthSignal(
                    "sin_regla_metodo", SignalLevel.INFO, "🌱",
                    "Hace ${days / 30} meses que no registras regla",
                    "Con tu método anticonceptivo es común que la regla se vuelva escasa o se vaya. Si te preocupa, coméntalo con tu médico.",
                    listOf(References.NHS_STOPPED),
                )
            } else {
                HealthSignal(
                    "sin_regla", SignalLevel.CONSULT, "🗓️",
                    "Hace ${days / 30} meses que no registras regla",
                    "Si no estás embarazada, tres meses sin regla es motivo para consultar. Si se te olvidó anotarla, puedes agregarla en el calendario.",
                    listOf(References.NHS_STOPPED, References.ACOG_AUB),
                )
            }
        }

        /** Manchado entre reglas o después de la intimidad (NHS). */
        val spotting = HealthRule { data, today ->
            val days = logsSince(data, today.minusDays(90), today)
                .count { "entre_reglas" in it.bleeding || "tras_relaciones" in it.bleeding }
            if (days < 2) null else HealthSignal(
                "manchado", SignalLevel.CONSULT, "🩸",
                "Sangrado fuera de la regla",
                "Marcaste $days días con manchado entre reglas o después de la intimidad. Cuando se repite, el NHS recomienda revisarlo con un médico.",
                listOf(References.NHS_BETWEEN),
            )
        }

        /** Dolor fuerte que se repite o dolor en lugares típicos de endometriosis (NHS). */
        val strongPain = HealthRule { data, today ->
            val logs = logsSince(data, today.minusDays(100), today)
            val strong = logs.count { it.pain >= 3 }
            val special = logs.count { log -> log.painPlaces.any { it in setOf("relaciones", "orinar", "bano") } }
            when {
                strong >= 4 || special >= 3 -> HealthSignal(
                    "dolor_fuerte", SignalLevel.CONSULT, "🌀",
                    "Dolor que se repite",
                    listOfNotNull(
                        "Registraste".takeIf { true },
                        "$strong días de dolor fuerte".takeIf { strong > 0 },
                        "y".takeIf { strong > 0 && special > 0 },
                        "$special días con dolor al orinar, al ir al baño o en la intimidad".takeIf { special > 0 },
                    ).joinToString(" ") +
                        ". Un dolor que no te deja hacer tus cosas no es algo que tengas que aguantar: cuéntaselo a tu médico.",
                    listOf(References.NHS_ENDO, References.NICE_ENDO),
                )
                else -> null
            }
        }

        /** Más de un dolor de cabeza por semana (NHS). */
        val frequentHeadaches = HealthRule { data, today ->
            val days = logsSince(data, today.minusDays(30), today).count { it.headache > 0 }
            if (days < 5) null else HealthSignal(
                "cabeza_frecuente", SignalLevel.CONSULT, "🤕",
                "Dolores de cabeza seguidos",
                "Tuviste dolor de cabeza $days días este último mes. Si te da más de una vez por semana, el NHS recomienda consultarlo.",
                listOf(References.NHS_MIGRAINE),
            )
        }

        /** Migraña con aura y anticonceptivo con estrógeno (criterios de la OMS). */
        val auraWithEstrogen = HealthRule { data, today ->
            val aura = logsSince(data, today.minusMonths(6), today).any { it.headacheAura }
            if (!aura || data.settings.contraception !in Catalog.withEstrogen) null else HealthSignal(
                "aura_estrogeno", SignalLevel.CONSULT, "💊",
                "Aura y método con estrógeno",
                "Registraste dolor de cabeza con aura y usas un método con estrógeno. Las guías de la OMS piden revisar esa combinación con tu médico. No dejes tu método sin hablarlo primero.",
                listOf(References.WHO_MEC),
            )
        }

        /** Migraña que llega con la regla (NHS y Migraine Trust). */
        val menstrualMigraine = HealthRule { data, today ->
            val cycles = HeadacheInsights.cyclesWithMenstrualHeadache(data, today.minusMonths(4), today)
            if (cycles < 2) null else HealthSignal(
                "migrana_menstrual", SignalLevel.INFO, "🌸",
                "Tus dolores de cabeza llegan con la regla",
                "En $cycles ciclos tuviste dolor de cabeza entre 2 días antes y 3 días después de que te bajó. Eso se llama migraña menstrual y tiene tratamientos: el NHS sugiere hablarlo con tu médico.",
                listOf(References.NHS_MIGRAINE),
            )
        }

        /** Flujo de color u olor distinto (NHS). */
        val discharge = HealthRule { data, today ->
            val days = logsSince(data, today.minusDays(14), today).count { it.discharge in Catalog.dischargeToCheck }
            if (days == 0) null else HealthSignal(
                "flujo", SignalLevel.CONSULT, "🌼",
                "Flujo distinto a lo normal",
                "Marcaste flujo verdoso, gris, con mal olor o grumoso con picazón. Puede ser una infección que se trata fácil: consúltalo y evita las duchas vaginales.",
                listOf(References.NHS_DISCHARGE),
            )
        }

        /** Ardor al orinar (NHS). */
        val urinary = HealthRule { data, today ->
            val days = logsSince(data, today.minusDays(7), today)
                .count { "ardor_orinar" in it.symptoms || "orinar" in it.painPlaces }
            if (days == 0) null else HealthSignal(
                "orina", SignalLevel.CONSULT, "🚽",
                "Ardor o dolor al orinar",
                "Puede ser una infección urinaria. Consulta pronto, y busca atención hoy si tienes fiebre, escalofríos o dolor en la espalda o los costados.",
                listOf(References.NHS_UTI),
            )
        }

        /** Sangrado después de 12 meses sin regla (NHS). */
        val bleedingAfterMenopause = HealthRule { data, today ->
            if (!data.settings.tracks(HealthModules.PERI)) return@HealthRule null
            val periods = data.sortedPeriods
            val recentBleed = logsSince(data, today.minusDays(30), today).filter { it.flow > 0 || it.bleeding.isNotEmpty() }
            if (recentBleed.isEmpty()) return@HealthRule null
            val firstBleed = recentBleed.minOf { it.localDate }
            val lastBefore = periods.lastOrNull { it.startDate.isBefore(firstBleed) }?.let { it.endDate ?: it.startDate }
            if (lastBefore == null || Dates.daysBetween(lastBefore, firstBleed) < 365) return@HealthRule null
            HealthSignal(
                "sangrado_menopausia", SignalLevel.CONSULT, "🌙",
                "Sangrado después de un año sin regla",
                "Cualquier sangrado después de 12 meses sin regla, aunque sea poquito, hay que revisarlo. Casi siempre no es grave, pero conviene ir pronto.",
                listOf(References.NHS_MENOPAUSE, References.NICE_MENOPAUSE),
            )
        }

        /**
         * Síntomas autoinmunes que se repiten en el último mes. La OWH pide anotar los síntomas
         * aunque parezcan no estar relacionados y llevarlos al médico; Johns Hopkins recomienda
         * no restarle importancia a un cansancio o una rigidez nuevos.
         */
        val autoimmunePattern = HealthRule { data, today ->
            val days = AutoimmuneInsights.keyDays(data, today.minusDays(30), today)
            if (days < 6) null else HealthSignal(
                "autoinmune", SignalLevel.CONSULT, "🦋",
                "Síntomas que se repiten",
                "Este mes anotaste $days días con cansancio que no se quita, articulaciones, ronchas o fiebre baja. " +
                    "Llévale tus gráficas a tu médico aunque parezcan cosas sueltas; si lo ve necesario, puede enviarte a reumatología.",
                listOf(References.OWH_AUTOIMMUNE, References.JHM_AUTOIMMUNE, References.NHS_RA),
            )
        }

        /**
         * Presión de 140/90 o más en el embarazo o en las semanas después del parto. La presión
         * alta sola no confirma una preeclampsia, pero el NHS pide atención inmediata si viene
         * con sus síntomas.
         */
        val pregnancyPressure = HealthRule { data, today ->
            if (!data.settings.isPregnant(today)) return@HealthRule null
            val high = BloodPressure.points(data, today.minusDays(7), today)
                .any { it.systolic >= 140 || it.diastolic >= 90 }
            if (!high) null else HealthSignal(
                "presion_embarazo", SignalLevel.URGENT, "🤰",
                "Presión alta en el embarazo",
                "Esta semana anotaste una presión de 140/90 o más. Cuéntaselo hoy a quien lleva tu control prenatal. " +
                    "Si además tienes dolor de cabeza fuerte, vista borrosa o luces, dolor debajo de las costillas, vómito " +
                    "o hinchazón repentina de cara, manos o pies, busca atención médica de inmediato.",
                listOf(References.NHS_PREECLAMPSIA, References.CDC_BP),
            )
        }

        /** Varias lecturas altas en el mes: una sola no basta, pero varias valen la pena (CDC, NHS). */
        val highPressure = HealthRule { data, today ->
            val high = BloodPressure.points(data, today.minusDays(30), today).count { it.systolic >= 130 || it.diastolic >= 80 }
            if (high < 3) null else HealthSignal(
                "presion_alta", SignalLevel.CONSULT, "🩺",
                "Presión alta varias veces",
                "Este mes anotaste $high lecturas de 130/80 o más. La presión alta casi nunca da síntomas, " +
                    "así que vale la pena revisarla con tu médico y llevarle tus registros.",
                listOf(References.CDC_BP, References.NHS_BP_TEST, References.HSF_WOMEN_BP),
            )
        }

        /** Presión baja con mareo que se repite (NHS). */
        val lowPressure = HealthRule { data, today ->
            val days = logsSince(data, today.minusDays(30), today).count { log ->
                BloodPressure.category(log) == BpCategory.LOW && "mareo" in log.symptoms
            }
            if (days < 2) null else HealthSignal(
                "presion_baja", SignalLevel.CONSULT, "🔽",
                "Presión baja con mareo",
                "Anotaste $days días con presión de menos de 90/60 y mareo. Si te sigue pasando, o te desmayas, el NHS recomienda consultarlo con tu médico.",
                listOf(References.NHS_LOW_BP),
            )
        }

        /** Ánimo bajo varios días seguidos: el mismo mensaje cálido de siempre. */
        val lowMood = HealthRule { data, today ->
            val streak = CareMessages.lowMoodStreak(data, today)
            if (!CareMessages.shouldReachOut(streak)) null else HealthSignal(
                "animo", SignalLevel.CONSULT, "🤍",
                "Varios días bajita",
                CareMessages.REACH_OUT,
                listOf(References.NHS_DEPRESSION),
            )
        }

        /** El anticonceptivo se cambia pronto. */
        val contraceptionDue = HealthRule { data, today ->
            val s = data.settings
            val next = s.contraceptionNextDate ?: return@HealthRule null
            if (s.contraception !in Catalog.withChangeDate) return@HealthRule null
            val days = Dates.daysBetween(today, next)
            if (days > 7) return@HealthRule null
            val method = Catalog.find(Catalog.contraceptives, s.contraception)?.label ?: "tu método"
            HealthSignal(
                "metodo", if (days < 0) SignalLevel.CONSULT else SignalLevel.INFO, "💊",
                when {
                    days < 0 -> "Se pasó la fecha de tu $method"
                    days == 0L -> "Hoy toca tu $method"
                    else -> "Tu $method toca en $days días"
                },
                if (days < 0) "La fecha era el ${Dates.dayMonth(next)}. Pregúntale a tu médico o farmacia qué hacer y usa condón mientras tanto."
                else "Lo tienes anotado para el ${Dates.dayMonth(next)}.",
                emptyList(),
            )
        }

        /** Cualquier sangrado en el embarazo se consulta (NHS). */
        val pregnancyBleeding = HealthRule { data, today ->
            if (!data.settings.isPregnant(today)) return@HealthRule null
            val bled = logsSince(data, today.minusDays(3), today).any { it.flow > 0 || it.bleeding.isNotEmpty() }
            if (!bled) null else HealthSignal(
                "embarazo_sangrado", SignalLevel.URGENT, "🤰",
                "Sangrado en el embarazo",
                "Marcaste sangrado estando embarazada. Llama hoy a tu médico, matrona o servicio de emergencias para que te digan qué hacer.",
                listOf(References.NHS_PREG_BLEEDING),
            )
        }

        /** Un año buscando embarazo (6 meses desde los 35): ACOG sugiere consultar. */
        val tryingLong = HealthRule { data, today ->
            if (!data.settings.tracks(HealthModules.FERTILITY)) return@HealthRule null
            val firstTest = data.logs.values.filter { it.ovulationTest != null }.minOfOrNull { it.localDate } ?: return@HealthRule null
            val months = java.time.temporal.ChronoUnit.MONTHS.between(firstTest, today)
            if (months < 12) null else HealthSignal(
                "buscando", SignalLevel.INFO, "🍼",
                "Llevas un buen tiempo buscando",
                "Si llevas un año intentando (o 6 meses si tienes 35 años o más), es buen momento para consultar. Es muy común y hay mucha ayuda.",
                listOf(References.ACOG_INFERTILITY, References.NICE_FERTILITY),
            )
        }

        /** Chequeos a los que ya les toca. */
        val checkupsDue = HealthRule { data, today ->
            val due = data.settings.checkups.filter { c -> c.nextDate?.let { !it.isAfter(today.plusDays(14)) } ?: false }
            if (due.isEmpty()) null else HealthSignal(
                "chequeos", SignalLevel.INFO, "🎀",
                if (due.size == 1) "Te toca: ${due.first().label}" else "Te tocan ${due.size} chequeos",
                due.joinToString("\n") { "• ${it.label}: desde el ${Dates.dayMonth(it.nextDate!!)}" },
                emptyList(),
            )
        }
    }
}
