package com.example.intapp.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Multipart
import retrofit2.http.Part
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.ResponseBody

interface IntApiService {
    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequest): Response<LoginResponse>

    @POST("api/auth/google")
    suspend fun loginWithGoogle(@Body request: GoogleSignInRequest): Response<LoginResponse>

    @POST("api/auth/signup")
    suspend fun signup(@Body request: SignupRequest): Response<SignupResponse>

    @GET("api/auth/account-exists")
    suspend fun accountExists(@Query("email") email: String): Response<AccountExistsResponse>

    @POST("api/auth/send-code")
    suspend fun sendVerificationCode(@Body request: SendVerificationCodeRequest): Response<VerificationCodeResponse>

    @POST("api/auth/verify-code")
    suspend fun verifyCode(@Body request: VerifyCodeRequest): Response<VerifyCodeResponse>

    @POST("api/auth/reset-password")
    suspend fun resetPassword(@Body request: ResetPasswordRequest): Response<AccountUpdateResponse>

    @DELETE("api/auth/session")
    suspend fun logout(): Response<ApiMessage>

    @GET("api/auth/account")
    suspend fun getAccount(@Query("accountId") accountId: String): Response<AccountResponse>

    @PATCH("api/auth/account")
    suspend fun updateProfile(@Body request: ProfileUpdateRequest): Response<AccountUpdateResponse>

    @Multipart
    @POST("api/auth/account/profile-picture")
    suspend fun uploadProfilePicture(@Part file: MultipartBody.Part): Response<AccountUpdateResponse>

    @DELETE("api/auth/account/profile-picture")
    suspend fun deleteProfilePicture(): Response<AccountUpdateResponse>

    @GET("api/auth/accounts")
    suspend fun getAccounts(): Response<AccountsResponse>

    @PATCH("api/auth/accounts")
    suspend fun updateAccount(@Body request: AccountUpdateRequest): Response<AccountUpdateResponse>

    @GET("api/dashboard/summary")
    suspend fun getDashboardSummary(): Response<DashboardSummary>

    @GET("api/dashboard/{resource}")
    suspend fun getDashboardItems(@Path("resource") resource: String): Response<DashboardItemsResponse>

    @POST("api/dashboard/{resource}")
    suspend fun createDashboardItem(@Path("resource") resource: String, @Body request: Map<String, Any>): Response<DashboardItemResponse>

    @PUT("api/dashboard/{resource}")
    suspend fun updateDashboardItem(@Path("resource") resource: String, @Body request: Map<String, Any>): Response<DashboardItemResponse>

    @DELETE("api/dashboard/{resource}")
    suspend fun deleteDashboardItem(@Path("resource") resource: String, @Query("id") id: String): Response<ApiMessage>

    @GET("api/dashboard/teachers")
    suspend fun getTeachers(): Response<TeachersResponse>

    @GET("api/academic/catalogue")
    suspend fun getAcademicCatalogue(@Query("academicYear") academicYear: String): Response<AcademicCatalogue>

    @GET("api/academic/subjects")
    suspend fun getAcademicSubjects(
        @Query("className") className: String,
        @Query("academicYear") academicYear: String
    ): Response<AcademicSubjectsResponse>

    @GET("api/chat")
    suspend fun getChatMessages(@Query("className") className: String): Response<ChatMessagesResponse>

    @DELETE("api/chat")
    suspend fun unsendChatMessage(@Query("messageId") messageId: Long): Response<ApiMessage>

    @POST("api/chat")
    suspend fun postChatMessage(@Body request: ChatMessageRequest): Response<PostedChatMessageResponse>

    @Multipart
    @POST("api/chat")
    suspend fun postChatAttachment(
        @Part("message") message: RequestBody,
        @Part("className") className: RequestBody?,
        @Part attachment: MultipartBody.Part
    ): Response<PostedChatMessageResponse>

    @GET("api/learning-materials")
    suspend fun getLearningMaterials(@Query("className") className: String): Response<LearningMaterialsResponse>

    @Multipart
    @POST("api/learning-materials")
    suspend fun uploadLearningMaterial(
        @Part("className") className: RequestBody,
        @Part("subjectId") subjectId: RequestBody,
        @Part("title") title: RequestBody,
        @Part file: MultipartBody.Part
    ): Response<LearningMaterialResponse>

    @DELETE("api/learning-materials")
    suspend fun deleteLearningMaterial(@Query("id") id: String): Response<ApiMessage>

    @GET("api/internships")
    suspend fun getInternships(): Response<InternshipsResponse>

    @POST("api/internships")
    suspend fun createInternship(@Body request: InternshipRequest): Response<InternshipResponse>

    @PUT("api/internships")
    suspend fun updateInternship(@Body request: InternshipRequest): Response<InternshipResponse>

    @DELETE("api/internships")
    suspend fun deleteInternship(@Query("id") id: String): Response<ApiMessage>

    @Multipart
    @POST("api/internships/{id}/apply")
    suspend fun applyToInternship(@Path("id") id: String, @Part cv: MultipartBody.Part): Response<ApiMessage>

    @GET("api/internships/{id}/applications")
    suspend fun getInternshipApplications(@Path("id") id: String): Response<InternshipApplicationsResponse>

    @GET("api/internships/applications/{applicationId}/cv")
    suspend fun downloadInternshipCv(@Path("applicationId") applicationId: String): Response<ResponseBody>

    @Multipart
    @POST("api/dashboard/announcements/{id}/attachment")
    suspend fun uploadAnnouncementAttachment(@Path("id") id: String, @Part file: MultipartBody.Part): Response<AnnouncementAttachmentResponse>
}
