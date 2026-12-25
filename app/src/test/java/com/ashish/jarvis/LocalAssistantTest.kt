package com.ashish.jarvis

import org.junit.Assert.assertTrue
import org.junit.Test

class LocalAssistantTest {
    @Test fun greetingGetsResponse() {
        assertTrue(LocalAssistant.reply("hello").isNotBlank())
    }
    @Test fun timeCommandGetsTimeResponse() {
        assertTrue(LocalAssistant.reply("what time is it").contains("time", ignoreCase = true))
    }
    @Test fun dateCommandGetsDateResponse() {
        assertTrue(LocalAssistant.reply("what is today's date").contains("Today is"))
    }
    @Test fun unknownMessageIsAcknowledged() {
        assertTrue(LocalAssistant.reply("explain quantum computing").contains("I received your message"))
    }
}
