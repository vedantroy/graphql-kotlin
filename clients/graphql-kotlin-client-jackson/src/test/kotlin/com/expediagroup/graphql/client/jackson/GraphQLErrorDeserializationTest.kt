/*
 * Copyright 2024 Expedia, Inc
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.expediagroup.graphql.client.jackson

import com.expediagroup.graphql.client.jackson.data.FirstQuery
import com.expediagroup.graphql.client.jackson.types.JacksonGraphQLResponse
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class GraphQLErrorDeserializationTest {

    private val serializer = GraphQLClientJacksonSerializer(jacksonObjectMapper())

    @Test
    fun `should deserialize error response with unknown fields in locations`() {
        val rawResponse = """{
            "data": null,
            "errors": [{
                "message": "Field not found",
                "locations": [{
                    "line": 5,
                    "column": 10,
                    "sourceName": "unknown-source",
                    "endLine": 5,
                    "endColumn": 20
                }],
                "path": ["query", "field"]
            }]
        }"""

        val result = serializer.deserialize(rawResponse, FirstQuery(FirstQuery.Variables()).responseType())
        assertNotNull(result.errors)
        assertEquals(1, result.errors?.size)
        assertEquals("Field not found", result.errors?.first()?.message)
        assertEquals(5, result.errors?.first()?.locations?.first()?.line)
        assertEquals(10, result.errors?.first()?.locations?.first()?.column)
    }

    @Test
    fun `should deserialize error response with unknown fields in error object`() {
        val rawResponse = """{
            "data": null,
            "errors": [{
                "message": "Validation error",
                "errorCode": "VALIDATION_001",
                "severity": "ERROR",
                "timestamp": "2024-01-01T00:00:00Z",
                "locations": [{ "line": 1, "column": 1 }],
                "path": ["mutation", "createUser"],
                "extensions": {
                    "code": "BAD_USER_INPUT",
                    "field": "email"
                }
            }]
        }"""

        val result = serializer.deserialize(rawResponse, FirstQuery(FirstQuery.Variables()).responseType())
        assertNotNull(result.errors)
        assertEquals(1, result.errors?.size)
        assertEquals("Validation error", result.errors?.first()?.message)
        assertEquals("BAD_USER_INPUT", result.errors?.first()?.extensions?.get("code"))
        assertEquals("email", result.errors?.first()?.extensions?.get("field"))
    }

    @Test
    fun `should deserialize error response with mixed type path elements`() {
        val rawResponse = """{
            "data": null,
            "errors": [{
                "message": "Array index error",
                "path": ["users", 0, "addresses", 2, "city"]
            }]
        }"""

        val result = serializer.deserialize(rawResponse, FirstQuery(FirstQuery.Variables()).responseType())
        assertNotNull(result.errors)
        assertEquals(1, result.errors?.size)
        val path = result.errors?.first()?.path
        assertNotNull(path)
        assertEquals(5, path.size)
        assertEquals("users", path[0])
        assertEquals(0, path[1])
        assertEquals("addresses", path[2])
        assertEquals(2, path[3])
        assertEquals("city", path[4])
    }

    @Test
    fun `should deserialize error response with nested extensions`() {
        val rawResponse = """{
            "data": null,
            "errors": [{
                "message": "Complex error",
                "extensions": {
                    "code": "INTERNAL_ERROR",
                    "details": {
                        "service": "user-service",
                        "traceId": "abc123",
                        "nested": {
                            "deep": "value"
                        }
                    },
                    "hints": ["Check input", "Retry later"]
                }
            }]
        }"""

        val result = serializer.deserialize(rawResponse, FirstQuery(FirstQuery.Variables()).responseType())
        assertNotNull(result.errors)
        assertEquals(1, result.errors?.size)
        val extensions = result.errors?.first()?.extensions
        assertNotNull(extensions)
        assertEquals("INTERNAL_ERROR", extensions["code"])
        @Suppress("UNCHECKED_CAST")
        val details = extensions["details"] as Map<String, Any?>
        assertEquals("user-service", details["service"])
        assertEquals("abc123", details["traceId"])
    }

    @Test
    fun `should deserialize error response with null optional fields`() {
        val rawResponse = """{
            "data": null,
            "errors": [{
                "message": "Minimal error"
            }]
        }"""

        val result = serializer.deserialize(rawResponse, FirstQuery(FirstQuery.Variables()).responseType())
        assertNotNull(result.errors)
        assertEquals(1, result.errors?.size)
        assertEquals("Minimal error", result.errors?.first()?.message)
        assertEquals(null, result.errors?.first()?.locations)
        assertEquals(null, result.errors?.first()?.path)
        assertEquals(null, result.errors?.first()?.extensions)
    }

    @Test
    fun `should deserialize multiple errors with different structures`() {
        val rawResponse = """{
            "data": { "stringResult": "partial" },
            "errors": [
                {
                    "message": "First error",
                    "locations": [{ "line": 1, "column": 1 }]
                },
                {
                    "message": "Second error",
                    "path": ["field"],
                    "extensions": { "code": "ERR_002" }
                },
                {
                    "message": "Third error with unknown fields",
                    "customField": "ignored",
                    "anotherUnknown": 12345
                }
            ]
        }"""

        val result = serializer.deserialize(rawResponse, FirstQuery(FirstQuery.Variables()).responseType())
        assertNotNull(result.data)
        assertEquals("partial", result.data?.stringResult)
        assertNotNull(result.errors)
        assertEquals(3, result.errors?.size)
        assertEquals("First error", result.errors?.get(0)?.message)
        assertEquals("Second error", result.errors?.get(1)?.message)
        assertEquals("Third error with unknown fields", result.errors?.get(2)?.message)
    }
}
