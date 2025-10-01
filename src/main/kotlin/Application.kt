package com.example

import io.ktor.server.application.*
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.http.*
import io.ktor.server.request.receive
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class Item(val id: Int, val name: String)

fun Application.module() {
    val items = mutableListOf<Item>()

    install(ContentNegotiation) {
        json(Json { prettyPrint = true; ignoreUnknownKeys = true })
    }
    install(StatusPages) {
        exception<Throwable> { call, cause ->
            call.respond(HttpStatusCode.InternalServerError, mapOf("error" to (cause.localizedMessage ?: "Unknown error")))
        }
        status(HttpStatusCode.NotFound) { call, _ ->
            call.respond(HttpStatusCode.NotFound, mapOf("error" to "Not Found"))
        }
    }
    routing {
        get("/items") {
            call.respond(items)
        }
        get("/items/{id}") {
            val id = call.parameters["id"]?.toIntOrNull()
            if (id == null) {
                call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Invalid or missing id"))
                return@get
            }
            val item = items.find { it.id == id }
            if (item == null) {
                call.respond(HttpStatusCode.NotFound, mapOf("error" to "Item not found"))
            } else {
                call.respond(item)
            }
        }
        post("/items") {
            val item = call.receive<Item>()
            if (items.any { it.id == item.id }) {
                call.respond(HttpStatusCode.Conflict, mapOf("error" to "Item with this id already exists"))
                return@post
            }
            items.add(item)
            call.respond(HttpStatusCode.Created, item)
        }
        delete("/items/{id}") {
            val id = call.parameters["id"]?.toIntOrNull()
            if (id == null) {
                call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Invalid or missing id"))
                return@delete
            }
            val removed = items.removeIf { it.id == id }
            if (!removed) {
                call.respond(HttpStatusCode.NotFound, mapOf("error" to "Item not found"))
            } else {
                call.respond(HttpStatusCode.OK, mapOf("message" to "Item deleted"))
            }
        }
        get("/search") {
            val nameQuery = call.request.queryParameters["name"]
            if (nameQuery == null) {
                call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Missing query parameter 'name'"))
                return@get
            }
            val matched = items.filter { it.name.contains(nameQuery, ignoreCase = true) }
            call.respond(matched)
        }
    }
}
