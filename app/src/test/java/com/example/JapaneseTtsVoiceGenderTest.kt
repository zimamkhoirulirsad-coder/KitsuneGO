package com.example

import com.example.data.audio.JapaneseTtsPlayer
import com.example.data.audio.SpeechContext
import com.example.data.audio.VoiceGender
import org.junit.Assert.assertEquals
import org.junit.Test

class JapaneseTtsVoiceGenderTest {

    @Test
    fun classifyVoiceGender_japaneseKnownIds() {
        assertEquals(VoiceGender.FEMALE, JapaneseTtsPlayer.classifyVoiceGender("ja-jp-x-jab-local"))
        assertEquals(VoiceGender.FEMALE, JapaneseTtsPlayer.classifyVoiceGender("ja-JP-x-htm-network"))
        assertEquals(VoiceGender.MALE, JapaneseTtsPlayer.classifyVoiceGender("ja-jp-x-jac-local"))
        assertEquals(VoiceGender.MALE, JapaneseTtsPlayer.classifyVoiceGender("ja-JP-x-jad-network"))
    }

    @Test
    fun classifyVoiceGender_explicitFemaleAndMaleMarkers() {
        assertEquals(VoiceGender.FEMALE, JapaneseTtsPlayer.classifyVoiceGender("id-id-x-dfz#female_1"))
        assertEquals(VoiceGender.FEMALE, JapaneseTtsPlayer.classifyVoiceGender("id-ID-x-dfz-female_2"))
        assertEquals(VoiceGender.MALE, JapaneseTtsPlayer.classifyVoiceGender("id-id-x-dfz#male_1"))
        assertEquals(VoiceGender.MALE, JapaneseTtsPlayer.classifyVoiceGender("id-ID-x-dfz-male-local"))
        assertEquals(VoiceGender.FEMALE, JapaneseTtsPlayer.classifyVoiceGender("ja-jp-x-jac#female_1"))
    }

    @Test
    fun classifyVoiceGender_femaleNameMarkers() {
        assertEquals(VoiceGender.FEMALE, JapaneseTtsPlayer.classifyVoiceGender("ja-JP-Nanami-Neural"))
        assertEquals(VoiceGender.FEMALE, JapaneseTtsPlayer.classifyVoiceGender("Microsoft Haruka Desktop"))
        assertEquals(VoiceGender.FEMALE, JapaneseTtsPlayer.classifyVoiceGender("id-id-putri-local"))
    }

    @Test
    fun classifyVoiceGender_unknownAndEmpty() {
        assertEquals(VoiceGender.UNKNOWN, JapaneseTtsPlayer.classifyVoiceGender("ja-jp-x-xyz-local"))
        assertEquals(VoiceGender.UNKNOWN, JapaneseTtsPlayer.classifyVoiceGender("id-id-x-dfz-local"))
        assertEquals(VoiceGender.UNKNOWN, JapaneseTtsPlayer.classifyVoiceGender(""))
    }

    @Test
    fun speechContext_defaultPitchIsNeutral() {
        SpeechContext.entries.forEach { context ->
            assertEquals(1.0f, context.defaultPitch, 0.0001f)
        }
    }
}
