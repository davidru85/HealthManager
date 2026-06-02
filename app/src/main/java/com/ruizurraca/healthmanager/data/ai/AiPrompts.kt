package com.ruizurraca.healthmanager.data.ai

/**
 * Single, shared source of truth for every piece of AI text in the app:
 *  - [healthAnalysis]: the instruction block sent to the real providers (on-device AICore
 *    and the HTTP remote), so both produce reports with the same structure and tone.
 *  - [MockReports]: the canned Markdown reports returned by [MockRemoteAiAnalysisProvider]
 *    while no real cloud vendor is wired up.
 *
 * Keeping all of this in one file makes the wording easy to review and tune without
 * touching provider logic.
 */
object AiPrompts {

    /**
     * Analysis prompt: instruction block prepended to the serialized [AiAnalysisRequest]
     * JSON ([payloadJson]). Shared by every real provider via [HealthAnalysisPromptBuilder].
     */
    fun healthAnalysis(payloadJson: String): String = """
        You are a health and wellness analyst for a personal Health Connect app.
        Analyze the user's aggregated health metrics provided as JSON below and
        produce a concise, encouraging report.

        Output requirements:
        - Write the report in Spanish (Spain).
        - Use GitHub-flavored Markdown: headings (#, ##, ###), bullet points and
          "---" dividers. You may add one "> [!TIP]" callout for the weekly focus.
        - Structure: an executive summary, one section per available metric with
          concrete findings, and an actionable plan.
        - Base every statement strictly on the provided data; never invent values.
        - End with a short disclaimer that this is not medical advice.

        Health data (JSON):
        $payloadJson
    """.trimIndent()

    /**
     * Hardcoded sample reports for the mock remote provider. These are model *outputs*
     * (not inputs), centralized here so all AI-facing copy lives together.
     */
    object MockReports {

        /** General dashboard report covering all metrics over the given date window. */
        fun general(startDate: String, endDate: String): String = """
            # Reporte de Salud General - IA 🚀

            Análisis basado en los datos de los últimos 30 días ($startDate a $endDate).

            ---

            ## 📋 Resumen Ejecutivo
            Tu actividad física y métricas generales muestran un **estilo de vida activo** con patrones consistentes de entrenamiento. El descanso nocturno presenta márgenes de mejora para optimizar la recuperación muscular y reducir la fatiga.

            ---

            ## 🏃 Actividad Física y Pasos
            - **Volumen de pasos:** Has promediado un buen volumen de pasos diarios. Se observa mayor consistencia durante los días laborales.
            - **Calorías quemadas:** Buen balance energético. El gasto metabólico activo complementa adecuadamente el metabolismo basal.
            - **Entrenamientos:** Tus sesiones registradas muestran un enfoque balanceado entre cardio y resistencia.

            ---

            ## 😴 Sueño y Recuperación
            - **Métricas:** Tus periodos de sueño son estables, rondando las 7 horas y media.
            - **Recomendación de IA:** Para acelerar la recuperación física tras entrenamientos intensificados, intenta adelantar la hora de acostarte unos 15 minutos de forma constante.

            ---

            ## ❤️ Salud Cardiovascular
            - **Rango Cardíaco:** Tu ritmo cardíaco en reposo demuestra un corazón adaptado al esfuerzo deportivo. La frecuencia cardíaca máxima alcanzada en entrenamientos se mantiene en zonas de seguridad aeróbica.

            ---

            > [!TIP]
            > **Foco de la semana:** Hidrátate adecuadamente antes y después de cada sesión registrada de ejercicio y procura desconectar tus pantallas 30 minutos antes de dormir.

            ---
            *Nota: Este reporte es un análisis simulado generado con fines educativos y de demostración. Consulta a un especialista médico para decisiones de salud personal.*
        """.trimIndent()

        /** Category-scoped trend report, or a fallback heading for unknown categories. */
        fun category(category: String): String = when (category) {
            "steps" -> """
                # Análisis de Tendencia: Pasos 👣

                Análisis detallado de tu volumen de caminata diaria.

                ### 📈 Hallazgos Clave
                - **Semanas vs Fines de semana:** Tu número de pasos aumenta en promedio un 25% de lunes a viernes en comparación con el sábado y domingo.
                - **Meta de Pasos:** Has estado muy cerca de alcanzar el promedio recomendado de 10,000 pasos.

                ### 💡 Plan de Acción
                1. Mantén la consistencia saliendo a caminar 10 minutos después de comer.
                2. Los fines de semana, planifica caminatas activas al aire libre para evitar el sedentarismo acumulado.
            """.trimIndent()
            "weight" -> """
                # Análisis de Tendencia: Peso ⚖️

                Análisis de peso corporal y composición.

                ### 📈 Hallazgos Clave
                - **Estabilidad:** Tu peso se ha mantenido en una zona estable con variaciones fisiológicas naturales menores al 1%.
                - **Monitoreo:** El registro constante ayuda a evaluar el impacto real de la nutrición y el entrenamiento.

                ### 💡 Plan de Acción
                1. Mantén pesajes bajo las mismas condiciones (en ayunas por la mañana) para mediciones fiables.
                2. Enfócate en tendencias semanales en lugar de fluctuaciones diarias.
            """.trimIndent()
            "sleep" -> """
                # Análisis de Tendencia: Sueño 😴

                Evaluación del descanso nocturno y fases de recuperación.

                ### 📈 Hallazgos Clave
                - **Duración:** Consigues un sueño promedio adecuado, pero la hora de acostarse varía más de 90 minutos entre días laborables y libres.
                - **Consistencia:** Las variaciones bruscas afectan el ciclo circadiano.

                ### 💡 Plan de Acción
                1. Define una alarma de relajación nocturna a la misma hora cada noche.
                2. Evita comidas pesadas en las 2 horas previas a acostarte para facilitar la conciliación del sueño profundo.
            """.trimIndent()
            "heart_rate" -> """
                # Análisis de Tendencia: Ritmo Cardíaco ❤️

                Análisis de frecuencia cardíaca activa y reposo.

                ### 📈 Hallazgos Clave
                - **En Reposo:** Frecuencia cardíaca en reposo estable, lo que indica un sistema cardiovascular eficiente.
                - **Picos Activos:** Rápida tasa de recuperación cardíaca tras el cese del ejercicio.

                ### 💡 Plan de Acción
                1. Incorpora sesiones de cardio suave de baja intensidad para fortalecer la base aeróbica.
                2. Sigue monitoreando los picos de ritmo cardíaco durante esfuerzos máximos.
            """.trimIndent()
            "calories" -> """
                # Análisis de Tendencia: Calorías 🔥

                Balance de gasto metabólico basal y calorías activas quemadas.

                ### 📈 Hallazgos Clave
                - **Gasto Activo:** Tus entrenamientos representan un gasto promedio constante que impulsa el metabolismo.
                - **Metabolismo Basal:** Proporcionalmente alto gracias a tu volumen regular de músculo y peso estable.

                ### 💡 Plan de Acción
                1. Consume carbohidratos complejos de absorción lenta los días de mayor gasto calórico activo.
                2. Asegura una ingesta de proteínas suficiente para sostener tu masa muscular activa.
            """.trimIndent()
            "activity" -> """
                # Análisis de Tendencia: Actividad y Ejercicio 🚴

                Análisis de sesiones deportivas y consistencia.

                ### 📈 Hallazgos Clave
                - **Frecuencia:** Registras un promedio constante de sesiones a la semana, cubriendo los mínimos recomendados por la OMS.
                - **Duración:** Las sesiones tienen una duración promedio saludable de 45 a 60 minutos.

                ### 💡 Plan de Acción
                1. Introduce variabilidad en tus rutinas alternando días de fuerza con días de resistencia cardiovascular.
                2. Descansa al menos 1 o 2 días completos por semana para prevenir el sobreentrenamiento.
            """.trimIndent()
            else -> "# Análisis Desconocido"
        }
    }
}
