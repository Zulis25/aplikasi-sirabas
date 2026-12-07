package com.stb.sirabas.data.remote

import okhttp3.MultipartBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Multipart
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Streaming

interface SirabasApi {

    @POST("auth/register")
    suspend fun register(
        @Body body: RegisterRequest
    ): Response<RegisterResponse>

    @POST("auth/login")
    suspend fun login(
        @Body body: LoginRequest
    ): Response<TokenResponse>

    @GET("me")
    suspend fun me(): Response<UserProfileDto>

    @PATCH("me")
    suspend fun updateProfile(
        @Body body: ProfilePatchRequest
    ): Response<UserProfileDto>

    @GET("raw-materials")
    suspend fun getRawMaterials(): Response<List<RawMaterialDto>>

    @GET("suppliers")
    suspend fun getSuppliers(): Response<List<SupplierDto>>

    @POST("raw-materials")
    suspend fun createRawMaterial(
        @Body body: RawMaterialRequest
    ): Response<RawMaterialCreatedDto>

    @GET("production/batches")
    suspend fun getProductionBatches(): Response<List<ProductionBatchDto>>

    @GET("production/orders")
    suspend fun getProductionOrders(): Response<List<ProductionOrderDto>>

    @GET("production/orders/pending-scans")
    suspend fun getPendingProductionScans(): Response<List<PendingProductionScanDto>>

    @POST("production/orders/{nomorInvoice}/scan")
    suspend fun scanOrderLabel(
        @Path("nomorInvoice") nomorInvoice: String,
        @Body body: ScanLabelRequest
    ): Response<Map<String, Any>>

    @POST("production/orders/{nomorInvoice}/confirm")
    suspend fun confirmOrderLabels(
        @Path("nomorInvoice") nomorInvoice: String,
        @Body body: ConfirmOrderLabelsRequest
    ): Response<Map<String, Any>>

    @POST("production/batches")
    suspend fun createProductionBatch(
        @Body body: ProductionRequest
    ): Response<Map<String, Any>>

    @POST("production/batches/{kodeBatch}/labels")
    suspend fun createLabels(
        @Path("kodeBatch") kodeBatch: String,
        @Body body: LabelsRequest
    ): Response<Map<String, Any>>

    @GET("products")
    suspend fun getProducts(): Response<List<ProductDto>>

    @GET("customers")
    suspend fun getCustomers(): Response<List<CustomerDto>>

    @POST("invoices")
    suspend fun createInvoice(
        @Body body: InvoiceRequest
    ): Response<InvoiceCreatedDto>

    @GET("invoices")
    suspend fun getInvoices(): Response<List<InvoiceDto>>

    @GET("invoices/{nomor}")
    suspend fun getInvoiceDetail(
        @Path("nomor") nomor: String
    ): Response<InvoiceDto>

    @POST("invoices/{nomor}/payments")
    suspend fun addPayment(
        @Path("nomor") nomor: String,
        @Body body: PaymentRequest
    ): Response<PaymentCreatedDto>

    @Multipart
    @POST("invoices/{nomor}/payments/{paymentId}/proof")
    suspend fun uploadPaymentProof(
        @Path("nomor") nomor: String,
        @Path("paymentId") paymentId: Long,
        @Part file: MultipartBody.Part
    ): Response<Map<String, Any>>

    @Streaming
    @GET("invoices/{nomor}/payments/{paymentId}/proof")
    suspend fun getPaymentProof(
        @Path("nomor") nomor: String,
        @Path("paymentId") paymentId: Long
    ): Response<ResponseBody>

    @POST("invoices/{nomor}/ship")
    suspend fun shipInvoice(
        @Path("nomor") nomor: String,
        @Body body: ShipRequest
    ): Response<Map<String, Any>>

    @GET("labels/{kodeKarung}/trace")
    suspend fun traceLabel(
        @Path("kodeKarung") kodeKarung: String
    ): Response<TraceDto>

    @GET("returns")
    suspend fun getReturns(): Response<List<ReturnDto>>

    @POST("returns")
    suspend fun createReturn(
        @Body body: ReturnRequest
    ): Response<Map<String, Any>>
}
