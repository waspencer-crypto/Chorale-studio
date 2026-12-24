
package com.choralestudio

import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import kotlin.concurrent.thread

class PcmWavRecorder {

    private val sampleRate = 48000
    private val channelConfig =
        AudioFormat.CHANNEL_IN_MONO
    private val audioFormat =
        AudioFormat.ENCODING_PCM_16BIT

    private var recorder: AudioRecord? = null
    private var recordingThread: Thread? = null
    private var isRecording = false
    private var rawFile: File? = null

    fun startRecording(outputWav: File) {
        check(!isRecording) { "Already recording" }

        val minBuffer = AudioRecord.getMinBufferSize(
            sampleRate,
            channelConfig,
            audioFormat
        )

        check(minBuffer > 0) {
            "This device does not support the recording format"
        }

        val bufferSize = minBuffer * 2

        val audioRecord = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            sampleRate,
            channelConfig,
            audioFormat,
            bufferSize
        )

        check(
            audioRecord.state == AudioRecord.STATE_INITIALIZED
        ) {
            audioRecord.release()
            "Could not initialise microphone"
        }

        val temporaryFile = File(
            outputWav.parentFile,
            outputWav.nameWithoutExtension + ".pcm"
        )

        recorder = audioRecord
        rawFile = temporaryFile

        audioRecord.startRecording()
        isRecording = true

        recordingThread = thread(
            start = true,
            name = "ChoraleAudioRecorder"
        ) {
            val buffer = ByteArray(bufferSize)

            FileOutputStream(temporaryFile).use { output ->
                while (isRecording) {
                    val count = audioRecord.read(
                        buffer,
                        0,
                        buffer.size
                    )

                    if (count > 0) {
                        output.write(buffer, 0, count)
                    }
                }
            }
        }
    }

    fun stopRecording(outputWav: File) {
        val audioRecord = recorder ?: return

        isRecording = false

        try {
            audioRecord.stop()
        } catch (_: IllegalStateException) {
        }

        recordingThread?.join()
        audioRecord.release()

        recorder = null
        recordingThread = null

        val pcm = rawFile ?: return

        writeWavFile(pcm, outputWav)

        pcm.delete()
        rawFile = null
    }

    private fun writeWavFile(
        pcmFile: File,
        wavFile: File
    ) {
        val dataSize = pcmFile.length().toInt()
        val byteRate = sampleRate * 2

        RandomAccessFile(wavFile, "rw").use { wav ->
            wav.setLength(0)

            wav.writeBytes("RIFF")
            writeInt(wav, dataSize + 36)
            wav.writeBytes("WAVE")
            wav.writeBytes("fmt ")
            writeInt(wav, 16)
            writeShort(wav, 1)
            writeShort(wav, 1)
            writeInt(wav, sampleRate)
            writeInt(wav, byteRate)
            writeShort(wav, 2)
            writeShort(wav, 16)
            wav.writeBytes("data")
            writeInt(wav, dataSize)

            pcmFile.inputStream().use { input ->
                input.copyTo(
                    object : java.io.OutputStream() {
                        override fun write(b: Int) {
                            wav.write(b)
                        }

                        override fun write(
                            b: ByteArray,
                            off: Int,
                            len: Int
                        ) {
                            wav.write(b, off, len)
                        }
                    }
                )
            }
        }
    }

    private fun writeInt(
        file: RandomAccessFile,
        value: Int
    ) {
        file.write(value and 0xff)
        file.write((value shr 8) and 0xff)
        file.write((value shr 16) and 0xff)
        file.write((value shr 24) and 0xff)
    }

    private fun writeShort(
        file: RandomAccessFile,
        value: Int
    ) {
        file.write(value and 0xff)
        file.write((value shr 8) and 0xff)
    }
}
