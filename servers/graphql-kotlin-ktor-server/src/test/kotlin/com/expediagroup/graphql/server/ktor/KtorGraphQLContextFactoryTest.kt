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

package com.expediagroup.graphql.server.ktor

import com.apollographql.federation.graphqljava.tracing.FederatedTracingInstrumentation.FEDERATED_TRACING_HEADER_NAME
import io.ktor.http.Headers
import io.ktor.server.request.ApplicationRequest
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class KtorGraphQLContextFactoryTest {

    @Test
    fun `DefaultKtorGraphQLContextFactory should include federated tracing header when present`() = runTest {
        val headers = mockk<Headers>()
        every { headers[FEDERATED_TRACING_HEADER_NAME] } returns "ftv1"
        val request = mockk<ApplicationRequest>()
        every { request.headers } returns headers

        val context = DefaultKtorGraphQLContextFactory().generateContext(request)
        assertEquals("ftv1", context.get<String>(FEDERATED_TRACING_HEADER_NAME))
    }

    @Test
    fun `DefaultKtorGraphQLContextFactory should return empty context when no tracing header`() = runTest {
        val headers = mockk<Headers>()
        every { headers[FEDERATED_TRACING_HEADER_NAME] } returns null
        val request = mockk<ApplicationRequest>()
        every { request.headers } returns headers

        val context = DefaultKtorGraphQLContextFactory().generateContext(request)
        assertNull(context.get<String>(FEDERATED_TRACING_HEADER_NAME))
    }

    @Test
    fun `DefaultKtorGraphQLContextFactory should handle different header values`() = runTest {
        val headers = mockk<Headers>()
        every { headers[FEDERATED_TRACING_HEADER_NAME] } returns "custom-trace-value"
        val request = mockk<ApplicationRequest>()
        every { request.headers } returns headers

        val context = DefaultKtorGraphQLContextFactory().generateContext(request)
        assertEquals("custom-trace-value", context.get<String>(FEDERATED_TRACING_HEADER_NAME))
    }
}
