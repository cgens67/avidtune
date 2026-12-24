package com.cgens67.avidtune.together

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import androidx.core.content.FileProvider
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import timber.log.Timber
import java.io.File
import java.io.FileOutputStream

object TogetherQrUtils {
    private const val TAG = "TogetherQrUtils"

    /**
     * Generates a crisp, scannable QR code with rounded modules and high contrast.
     */
    fun generateQrBitmap(
        content: String,
        sizePx: Int = 512,
        fgColor: Int = Color.parseColor("#111318"),
        bgColor: Int = Color.WHITE,
        rounded: Boolean = true,
    ): Bitmap? {
        return try {
            val hints = mapOf(
                EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
                EncodeHintType.MARGIN to 0,
                EncodeHintType.CHARACTER_SET to "UTF-8",
            )
            val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, 0, 0, hints)
            val moduleCount = matrix.width
            val quietZoneModules = 2
            val totalModules = moduleCount + quietZoneModules * 2
            val cellSize = sizePx.toFloat() / totalModules.toFloat()

            val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.drawColor(bgColor)

            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = fgColor
                style = Paint.Style.FILL
            }

            if (!rounded) {
                for (y in 0 until moduleCount) {
                    for (x in 0 until moduleCount) {
                        if (matrix[x, y]) {
                            val left = (x + quietZoneModules) * cellSize
                            val top = (y + quietZoneModules) * cellSize
                            canvas.drawRect(left, top, left + cellSize + 0.5f, top + cellSize + 0.5f, paint)
                        }
                    }
                }
            } else {
                val rect = RectF()
                val radius = cellSize * 0.34f
                for (y in 0 until moduleCount) {
                    for (x in 0 until moduleCount) {
                        if (!matrix[x, y]) continue
                        val left = (x + quietZoneModules) * cellSize
                        val top = (y + quietZoneModules) * cellSize
                        val isFinder =
                            (x < 7 && y < 7) ||
                                (x >= moduleCount - 7 && y < 7) ||
                                (x < 7 && y >= moduleCount - 7)
                        if (isFinder) {
                            canvas.drawRect(left, top, left + cellSize + 0.5f, top + cellSize + 0.5f, paint)
                        } else {
                            rect.set(
                                left + cellSize * 0.04f,
                                top + cellSize * 0.04f,
                                left + cellSize * 0.96f,
                                top + cellSize * 0.96f,
                            )
                            canvas.drawRoundRect(rect, radius, radius, paint)
                        }
                    }
                }
            }
            bitmap
        } catch (t: Throwable) {
            Timber.tag(TAG).e(t, "Failed to generate QR bitmap")
            null
        }
    }

    /**
     * Renders a branded, shareable invite pass PNG containing the host name,
     * mode badge, spaced 6-digit PIN, and crisp rounded QR code.
     */
    fun generateInviteCardBitmap(
        content: String,
        pin: String,
        hostName: String,
        isOnline: Boolean,
        appLabel: String,
        modeLabel: String,
        hostLabel: String,
        hintLabel: String,
        accentColor: Int = Color.parseColor("#6750A4"),
        onAccentColor: Int = Color.WHITE,
        surfaceColor: Int = Color.parseColor("#141218"),
        onSurfaceColor: Int = Color.parseColor("#F5EFF7"),
        mutedColor: Int = Color.parseColor("#CAC4D0"),
    ): Bitmap? {
        return try {
            val width = 960
            val height = 1220
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)

            // Subtle tinted vertical backdrop
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, width.toFloat(), height.toFloat(),
                    intArrayOf(blendColors(surfaceColor, accentColor, 0.28f), surfaceColor),
                    null,
                    Shader.TileMode.CLAMP,
                )
            }
            val outerRect = RectF(0f, 0f, width.toFloat(), height.toFloat())
            canvas.drawRoundRect(outerRect, 64f, 64f, bgPaint)

            // Soft border
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 3f
                color = adjustAlpha(onSurfaceColor, 0.12f)
            }
            canvas.drawRoundRect(RectF(2f, 2f, width - 2f, height - 2f), 62f, 62f, borderPaint)

            // Header title
            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = onSurfaceColor
                textSize = 44f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(appLabel, width / 2f, 108f, titlePaint)

            // Mode pill
            val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentColor }
            val modeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = onAccentColor
                textSize = 26f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val modeTextWidth = modeTextPaint.measureText(modeLabel)
            val pillW = (modeTextWidth + 68f).coerceAtLeast(180f)
            val pillRect = RectF((width - pillW) / 2f, 134f, (width + pillW) / 2f, 188f)
            canvas.drawRoundRect(pillRect, 27f, 27f, pillPaint)
            canvas.drawText(modeLabel, width / 2f, pillRect.centerY() + 9f, modeTextPaint)

            // White rounded QR frame
            val qrFrameSize = 620f
            val qrFrameLeft = (width - qrFrameSize) / 2f
            val qrFrameTop = 232f
            val qrFrameRect = RectF(qrFrameLeft, qrFrameTop, qrFrameLeft + qrFrameSize, qrFrameTop + qrFrameSize)
            val qrFramePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                setShadowLayer(28f, 0f, 12f, Color.argb(60, 0, 0, 0))
            }
            canvas.drawRoundRect(qrFrameRect, 48f, 48f, qrFramePaint)

            val qrBmp = generateQrBitmap(
                content = content,
                sizePx = 560,
                fgColor = Color.parseColor("#111318"),
                bgColor = Color.WHITE,
                rounded = true,
            )
            if (qrBmp != null) {
                val clipPath = Path().apply {
                    addRoundRect(
                        RectF(qrFrameLeft + 30f, qrFrameTop + 30f, qrFrameLeft + qrFrameSize - 30f, qrFrameTop + qrFrameSize - 30f),
                        32f, 32f, Path.Direction.CW,
                    )
                }
                canvas.save()
                canvas.clipPath(clipPath)
                canvas.drawBitmap(qrBmp, qrFrameLeft + 30f, qrFrameTop + 30f, null)
                canvas.restore()
                qrBmp.recycle()
            }

            // Formatted spaced PIN
            val formattedPin = formatTogetherPin(pin)
            val pinPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = onSurfaceColor
                textSize = 96f
                letterSpacing = 0.14f
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(formattedPin, width / 2f, 976f, pinPaint)

            // Host line
            val hostPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = onSurfaceColor
                textSize = 34f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val truncatedHost = if (hostName.length > 26) hostName.take(25) + "…" else hostName
            canvas.drawText("$hostLabel · $truncatedHost", width / 2f, 1054f, hostPaint)

            // Subtle hint
            val hintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = mutedColor
                textSize = 27f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(hintLabel, width / 2f, 1116f, hintPaint)

            // Footer indicator
            val footPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = adjustAlpha(mutedColor, 0.7f)
                textSize = 22f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(if (isOnline) "avt.together • Worldwide" else "avt.together • Local Wi-Fi", width / 2f, 1168f, footPaint)

            bitmap
        } catch (t: Throwable) {
            Timber.tag(TAG).e(t, "Failed to render invite card bitmap")
            null
        }
    }

    fun formatTogetherPin(pin: String): String {
        val digits = pin.filter { it.isDigit() }
        return if (digits.length == 6) "${digits.substring(0, 3)} ${digits.substring(3, 6)}" else pin
    }

    private fun blendColors(base: Int, overlay: Int, ratio: Float): Int {
        val inv = 1f - ratio
        val r = (Color.red(base) * inv + Color.red(overlay) * ratio).toInt().coerceIn(0, 255)
        val g = (Color.green(base) * inv + Color.green(overlay) * ratio).toInt().coerceIn(0, 255)
        val b = (Color.blue(base) * inv + Color.blue(overlay) * ratio).toInt().coerceIn(0, 255)
        return Color.rgb(r, g, b)
    }

    private fun adjustAlpha(color: Int, factor: Float): Int {
        val alpha = (Color.alpha(color) * factor).toInt().coerceIn(0, 255)
        return Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color))
    }

    fun decodeQrFromBitmap(bitmap: Bitmap): String? {
        return try {
            val width = bitmap.width
            val height = bitmap.height
            val pixels = IntArray(width * height)
            bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
            val source = RGBLuminanceSource(width, height, pixels)
            val binaryBitmap = BinaryBitmap(HybridBinarizer(source))
            val hints = mapOf(
                DecodeHintType.TRY_HARDER to true,
                DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
            )
            MultiFormatReader().decode(binaryBitmap, hints).text
        } catch (_: Throwable) {
            null
        }
    }

    fun decodeQrFromUri(context: Context, uri: Uri): String? {
        return try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, boundsOpts)
            }
            var sampleSize = 1
            val maxDim = maxOf(boundsOpts.outWidth, boundsOpts.outHeight)
            while (maxDim / sampleSize > 1400) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val bmp = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: return null
            try {
                decodeQrFromBitmap(bmp)
            } finally {
                bmp.recycle()
            }
        } catch (t: Throwable) {
            Timber.tag(TAG).w(t, "Failed to decode QR from photo URI")
            null
        }
    }

    fun shareQrInvite(
        context: Context,
        bitmap: Bitmap,
        inviteLink: String,
        shareText: String = inviteLink,
    ) {
        try {
            val qrFile = File(context.cacheDir, "avidtune_together_invite.png")
            FileOutputStream(qrFile).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
                fos.flush()
            }
            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.FileProvider",
                qrFile,
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, contentUri)
                putExtra(Intent.EXTRA_TEXT, shareText)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, null))
        } catch (t: Throwable) {
            Timber.tag(TAG).e(t, "Failed to share QR invite")
        }
    }
}
