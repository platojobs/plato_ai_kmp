package com.platojobs.life.feature.orderdetail

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import java.util.Locale

/** 到店核销凭证：二维码内容与 6 位数字核销码均由订单号确定性生成，无需额外存储。 */
object OrderCode {

    fun sixDigits(orderId: String): String =
        String.format(Locale.CHINA, "%06d", Math.floorMod(orderId.hashCode(), 1_000_000))

    fun payload(orderId: String): String = "SHIGUANG|ORDER|$orderId|${sixDigits(orderId)}"

    fun qrBitmap(orderId: String, sizePx: Int): Bitmap {
        val hints = mapOf(
            EncodeHintType.MARGIN to 1,
            EncodeHintType.CHARACTER_SET to "UTF-8"
        )
        val matrix = QRCodeWriter().encode(
            payload(orderId), BarcodeFormat.QR_CODE, sizePx, sizePx, hints
        )
        val pixels = IntArray(sizePx * sizePx)
        for (y in 0 until sizePx) {
            val offset = y * sizePx
            for (x in 0 until sizePx) {
                pixels[offset + x] = if (matrix[x, y]) Color.BLACK else Color.WHITE
            }
        }
        return Bitmap.createBitmap(pixels, sizePx, sizePx, Bitmap.Config.ARGB_8888)
    }
}
