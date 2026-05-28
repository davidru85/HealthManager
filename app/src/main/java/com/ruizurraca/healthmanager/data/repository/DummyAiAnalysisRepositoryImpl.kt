package com.ruizurraca.healthmanager.data.repository

import com.ruizurraca.healthmanager.domain.model.AiAnalysisRequest
import com.ruizurraca.healthmanager.domain.model.AiAnalysisResponse
import com.ruizurraca.healthmanager.domain.repository.AiAnalysisProvider
import kotlinx.coroutines.delay
import java.time.Instant
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DummyAiAnalysisRepositoryImpl @Inject constructor() : AiAnalysisProvider {
    override val id: String = "dummy_ai_provider"
    override val displayName: String = "Dummy/Mock AI Provider"

    override suspend fun analyzeHealthData(request: AiAnalysisRequest): AiAnalysisResponse {
        // Simulate network latency (1.5 seconds)
        delay(1500)

        // Determine request type based on payload
        val metrics = request.metrics
        val category = when {
            metrics.steps.isNotEmpty() && metrics.weight.isEmpty() && metrics.sleep.isEmpty() && metrics.heartRateSummary.isEmpty() && metrics.calories.isEmpty() && metrics.activities.isEmpty() -> "steps"
            metrics.weight.isNotEmpty() && metrics.steps.isEmpty() && metrics.sleep.isEmpty() && metrics.heartRateSummary.isEmpty() && metrics.calories.isEmpty() && metrics.activities.isEmpty() -> "weight"
            metrics.sleep.isNotEmpty() && metrics.steps.isEmpty() && metrics.weight.isEmpty() && metrics.heartRateSummary.isEmpty() && metrics.calories.isEmpty() && metrics.activities.isEmpty() -> "sleep"
            metrics.heartRateSummary.isNotEmpty() && metrics.steps.isEmpty() && metrics.weight.isEmpty() && metrics.sleep.isEmpty() && metrics.calories.isEmpty() && metrics.activities.isEmpty() -> "heart_rate"
            metrics.calories.isNotEmpty() && metrics.steps.isEmpty() && metrics.weight.isEmpty() && metrics.sleep.isEmpty() && metrics.heartRateSummary.isEmpty() && metrics.activities.isEmpty() -> "calories"
            metrics.activities.isNotEmpty() && metrics.steps.isEmpty() && metrics.weight.isEmpty() && metrics.sleep.isEmpty() && metrics.heartRateSummary.isEmpty() && metrics.calories.isEmpty() -> "activity"
            else -> null // General Dashboard Analysis
        }

        val markdown = if (category != null) {
            getCategoryMockReport(category)
        } else {
            getGeneralMockReport(request)
        }

        return AiAnalysisResponse(
            reportId = UUID.randomUUID().toString(),
            timestampIso = Instant.now().toString(),
            markdownReport = markdown
        )
    }

    private fun getGeneralMockReport(request: AiAnalysisRequest): String {
        return """
            # Reporte de Salud General - IA 🚀
            
            Análisis basado en los datos de los últimos 30 días (${request.syncRange.startIso.substring(0,10)} a ${request.syncRange.endIso.substring(0,10)}).
            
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
    }

    private fun getCategoryMockReport(category: String): String {
        return when (category) {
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
