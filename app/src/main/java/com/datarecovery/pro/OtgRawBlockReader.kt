package com.datarecovery.pro

import android.content.Context
import android.hardware.usb.UsbConstants
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import java.io.File
import java.io.FileOutputStream

/**
 * Non-Root Android USB OTG Pendrive & SD Card Mass-Storage Scanner Starter.
 * Uses Android's UsbManager to claim USB Mass Storage (Class 8) interfaces
 * and carve JPEG/PNG/PDF signatures directly from raw sectors (via libaums / SCSI READ_10).
 */
class OtgRawBlockReader(private val context: Context) {

    private val usbManager = context.getSystemService(Context.USB_SERVICE) as UsbManager

    fun findConnectedUsbDrives(): List<UsbDevice> {
        return usbManager.deviceList.values.filter { device ->
            (0 until device.interfaceCount).any { idx ->
                device.getInterface(idx).interfaceClass == UsbConstants.USB_CLASS_MASS_STORAGE
            }
        }
    }

    /**
     * Carves JPEG files from a raw byte buffer read from USB Mass Storage sectors.
     * Pair with `com.github.mjdev:libaums` BlockDeviceDriver.read(devOffset, byteBuffer)
     * for full non-root sector-by-sector pendrive / SD card deep recovery on Android.
     */
    fun carveJpegFromBuffer(rawBuffer: ByteArray, outputDir: File): List<File> {
        outputDir.mkdirs()
        val recovered = mutableListOf<File>()
        var pos = 0
        var count = 1

        while (pos < rawBuffer.size - 4) {
            // JPEG SOI: FF D8 FF
            if (rawBuffer[pos] == 0xFF.toByte() &&
                rawBuffer[pos + 1] == 0xD8.toByte() &&
                rawBuffer[pos + 2] == 0xFF.toByte()
            ) {
                val endIdx = findJpegEoi(rawBuffer, pos + 3)
                if (endIdx != -1 && endIdx - pos > 512) {
                    val outFile = File(outputDir, "otg_recovered_${count++}.jpg")
                    FileOutputStream(outFile).use { fos ->
                        fos.write(rawBuffer, pos, (endIdx + 2) - pos)
                    }
                    recovered.add(outFile)
                    pos = endIdx + 2
                    continue
                }
            }
            pos++
        }
        return recovered
    }

    private fun findJpegEoi(buf: ByteArray, start: Int): Int {
        for (i in start until buf.size - 1) {
            if (buf[i] == 0xFF.toByte() && buf[i + 1] == 0xD9.toByte()) {
                return i
            }
        }
        return -1
    }
}
