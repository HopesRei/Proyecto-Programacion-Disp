package com.example.proyectofinal.data

import com.example.proyectofinal.model.CareerItem
import com.example.proyectofinal.model.StudyDocument
import kotlinx.coroutines.delay

interface DocumentRepository {
    fun getCareers(): List<CareerItem>
    fun getDocuments(): List<StudyDocument>
    fun addDocument(document: StudyDocument): List<StudyDocument>
    suspend fun syncDocuments(): List<StudyDocument>
}

class InMemoryDocumentRepository : DocumentRepository {

    private val careers = listOf(
        CareerItem("AI", "Licenciatura en Administración Industrial", "Escolarizada", "CIENCIAS SOCIALES Y ADMINISTRATIVAS"),
        CareerItem("II", "Ingeniería en Informática", "Escolarizada", "INGENIERÍA Y CIENCIAS FÍSICO MATEMÁTICAS"),
        CareerItem("IT", "Ingeniería en Transporte", "Escolarizada", "INGENIERÍA Y CIENCIAS FÍSICO MATEMÁTICAS"),
        CareerItem("IF", "Ingeniería Ferroviaria", "Escolarizada", "INGENIERÍA Y CIENCIAS FÍSICO MATEMÁTICAS"),
        CareerItem("IN", "Ingeniería Industrial", "Escolarizada", "INGENIERÍA Y CIENCIAS FÍSICO MATEMÁTICAS"),
        CareerItem("CI", "Licenciatura en Ciencias de la Informática", "Escolarizada", "INGENIERÍA Y CIENCIAS FÍSICO MATEMÁTICAS")
    )

    private val documents = mutableListOf(
        StudyDocument(1, "Resumen Unidad 2: Bases de Datos", "Bases de Datos - @maria_g", "Ingeniería en Informática", "Bases de Datos", "Dr. Juan Pérez", "@maria_g", "Apuntes", "hace 2 h", true),
        StudyDocument(2, "Temas del extra de Programación", "Programación Avanzada - @luis_r", "Ingeniería en Informática", "Programación Avanzada", "Dra. María Gómez", "@luis_r", "Exámenes", "hace 5 h", false),
        StudyDocument(3, "Presentación: Modelo OSI explicado", "Redes de Computadoras - @diego_t", "Ingeniería en Informática", "Redes de Computadoras", "Dr. Carlos Ruiz", "@diego_t", "Contenido", "ayer", true),
        StudyDocument(4, "Guía de Cálculo Integral resuelta", "Cálculo Integral - @ana_p", "Licenciatura en Ciencias de la Informática", "Cálculo Integral", "Dra. Sofia Lopez", "@ana_p", "Apuntes", "hace 2 d", true),
        StudyDocument(5, "Reactivos de Estructuras de Datos", "Estructuras de Datos - @karla_m", "Ingeniería en Informática", "Estructuras de Datos", "Dr. Juan Pérez", "@karla_m", "Exámenes", "hace 1 d", true)
    )

    override fun getCareers(): List<CareerItem> = careers

    override fun getDocuments(): List<StudyDocument> = documents.toList()

    override fun addDocument(document: StudyDocument): List<StudyDocument> {
        val nextId = (documents.maxOfOrNull { it.id } ?: 0L) + 1L
        documents.add(document.copy(id = nextId))
        return documents.toList()
    }

    override suspend fun syncDocuments(): List<StudyDocument> {
        delay(1200)
        for (i in documents.indices) {
            documents[i] = documents[i].copy(isSynced = true)
        }
        return documents.toList()
    }
}
