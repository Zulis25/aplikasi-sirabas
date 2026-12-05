package com.stb.sirabas.data.repository

import android.content.ContentResolver
import android.net.Uri
import com.stb.sirabas.data.remote.InvoiceCreatedDto
import com.stb.sirabas.data.remote.InvoiceDto
import com.stb.sirabas.data.remote.InvoiceRequest
import com.stb.sirabas.data.remote.PaymentCreatedDto
import com.stb.sirabas.data.remote.PaymentRequest
import com.stb.sirabas.data.remote.ProductDto
import com.stb.sirabas.data.remote.ReturnDto
import com.stb.sirabas.data.remote.ReturnRequest
import com.stb.sirabas.data.remote.ShipRequest
import com.stb.sirabas.data.remote.SirabasApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MultipartBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.ByteArrayOutputStream
import java.io.IOException

private const val MAX_PAYMENT_PROOF_BYTES = 10 * 1024 * 1024

class PenjualanRepository(private val api: SirabasApi) {

    suspend fun getProducts(): ApiResult<List<ProductDto>> {
        return try {
            val response = api.getProducts()
            if (response.isSuccessful && response.body() != null) {
                ApiResult.Success(response.body()!!)
            } else {
                ApiResult.Error("Gagal mengambil katalog produk (${response.code()})", response.code())
            }
        } catch (e: Exception) {
            ApiResult.Error("Gagal terhubung ke server: ${e.localizedMessage}")
        }
    }

    suspend fun getCustomers(): ApiResult<List<com.stb.sirabas.data.remote.CustomerDto>> {
        return try {
            val response = api.getCustomers()
            if (response.isSuccessful && response.body() != null) {
                ApiResult.Success(response.body()!!)
            } else {
                ApiResult.Error("Gagal mengambil daftar pelanggan (${response.code()})", response.code())
            }
        } catch (e: Exception) {
            ApiResult.Error("Gagal terhubung ke server: ${e.localizedMessage}")
        }
    }

    suspend fun getInvoices(): ApiResult<List<InvoiceDto>> {
        return try {
            val response = api.getInvoices()
            if (response.isSuccessful && response.body() != null) {
                ApiResult.Success(response.body()!!)
            } else {
                ApiResult.Error("Gagal mengambil daftar invoice (${response.code()})", response.code())
            }
        } catch (e: Exception) {
            ApiResult.Error("Gagal terhubung ke server: ${e.localizedMessage}")
        }
    }

    suspend fun getInvoiceDetail(nomor: String): ApiResult<InvoiceDto> {
        return try {
            val response = api.getInvoiceDetail(nomor)
            if (response.isSuccessful && response.body() != null) {
                ApiResult.Success(response.body()!!)
            } else {
                ApiResult.Error("Gagal mengambil detail invoice (${response.code()})", response.code())
            }
        } catch (e: Exception) {
            ApiResult.Error("Gagal terhubung ke server: ${e.localizedMessage}")
        }
    }

    suspend fun createInvoice(request: InvoiceRequest): ApiResult<InvoiceCreatedDto> {
        return try {
            val response = api.createInvoice(request)
            if (response.isSuccessful && response.body() != null) {
                ApiResult.Success(response.body()!!)
            } else {
                val err = response.errorBody()?.string().orEmpty()
                ApiResult.Error(
                    "Gagal membuat invoice: ${err.ifBlank { "respons server kosong" }}",
                    response.code()
                )
            }
        } catch (e: Exception) {
            ApiResult.Error("Gagal terhubung ke server: ${e.localizedMessage}")
        }
    }

    suspend fun addPayment(
        nomorInvoice: String,
        jumlah: Long,
        metodeBayar: String
    ): ApiResult<PaymentCreatedDto> {
        return try {
            val response = api.addPayment(nomorInvoice, PaymentRequest(jumlah, metodeBayar))
            if (response.isSuccessful && response.body() != null) {
                ApiResult.Success(response.body()!!)
            } else {
                val err = response.errorBody()?.string().orEmpty()
                ApiResult.Error(
                    "Gagal mencatat pembayaran: ${err.ifBlank { "respons server kosong" }}",
                    response.code()
                )
            }
        } catch (e: Exception) {
            ApiResult.Error("Gagal terhubung ke server: ${e.localizedMessage}")
        }
    }

    suspend fun uploadPaymentProof(
        nomorInvoice: String,
        paymentId: Long,
        resolver: ContentResolver,
        uri: Uri
    ): ApiResult<Unit> {
        return try {
            val bytes = withContext(Dispatchers.IO) {
                readPaymentProof(resolver, uri)
            }
            val mediaType = resolver.getType(uri)
                ?.toMediaTypeOrNull()
                ?: "application/octet-stream".toMediaType()
            val file = MultipartBody.Part.createFormData(
                "file",
                "bukti-transfer",
                bytes.toRequestBody(mediaType)
            )
            val response = api.uploadPaymentProof(nomorInvoice, paymentId, file)
            if (response.isSuccessful) {
                ApiResult.Success(Unit)
            } else {
                val err = response.errorBody()?.string().orEmpty()
                ApiResult.Error(
                    "Gagal mengunggah bukti transfer: ${err.ifBlank { "respons server kosong" }}",
                    response.code()
                )
            }
        } catch (e: Exception) {
            ApiResult.Error("Gagal mengunggah bukti transfer: ${e.localizedMessage}")
        }
    }

    suspend fun getPaymentProof(
        nomorInvoice: String,
        paymentId: Long
    ): ApiResult<ByteArray> {
        return try {
            val response = api.getPaymentProof(nomorInvoice, paymentId)
            val body = response.body()
            if (response.isSuccessful && body != null) {
                ApiResult.Success(withContext(Dispatchers.IO) { body.use { it.bytes() } })
            } else {
                val err = response.errorBody()?.string().orEmpty()
                ApiResult.Error(
                    "Gagal mengambil bukti transfer: ${err.ifBlank { "respons server kosong" }}",
                    response.code()
                )
            }
        } catch (e: Exception) {
            ApiResult.Error("Gagal terhubung ke server: ${e.localizedMessage}")
        }
    }

    suspend fun shipInvoice(nomorInvoice: String, kodeKarungList: List<String>): ApiResult<Unit> {
        return try {
            val response = api.shipInvoice(nomorInvoice, ShipRequest(kodeKarungList))
            if (response.isSuccessful) {
                ApiResult.Success(Unit)
            } else {
                val err = response.errorBody()?.string().orEmpty()
                ApiResult.Error("Gagal mengirim karung: $err", response.code())
            }
        } catch (e: Exception) {
            ApiResult.Error("Gagal terhubung ke server: ${e.localizedMessage}")
        }
    }

    suspend fun getReturns(): ApiResult<List<ReturnDto>> {
        return try {
            val response = api.getReturns()
            if (response.isSuccessful && response.body() != null) {
                ApiResult.Success(response.body()!!)
            } else {
                ApiResult.Error("Gagal mengambil daftar retur (${response.code()})", response.code())
            }
        } catch (e: Exception) {
            ApiResult.Error("Gagal terhubung ke server: ${e.localizedMessage}")
        }
    }

    suspend fun createReturn(request: ReturnRequest): ApiResult<Unit> {
        return try {
            val response = api.createReturn(request)
            if (response.isSuccessful) {
                ApiResult.Success(Unit)
            } else {
                val err = response.errorBody()?.string().orEmpty()
                ApiResult.Error("Gagal mencatat retur: $err", response.code())
            }
        } catch (e: Exception) {
            ApiResult.Error("Gagal terhubung ke server: ${e.localizedMessage}")
        }
    }

    private fun readPaymentProof(
        resolver: ContentResolver,
        uri: Uri
    ): ByteArray {
        val input = resolver.openInputStream(uri)
            ?: throw IOException("File bukti transfer tidak dapat dibuka")
        input.use { stream ->
            val output = ByteArrayOutputStream()
            val buffer = ByteArray(8 * 1024)
            var totalBytes = 0
            while (true) {
                val bytesRead = stream.read(buffer)
                if (bytesRead < 0) break
                totalBytes += bytesRead
                if (totalBytes > MAX_PAYMENT_PROOF_BYTES) {
                    throw IOException("Ukuran gambar maksimal 10 MB")
                }
                output.write(buffer, 0, bytesRead)
            }
            return output.toByteArray()
        }
    }
}
