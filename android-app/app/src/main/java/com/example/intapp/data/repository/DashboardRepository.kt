package com.example.intapp.data.repository

import com.example.intapp.data.remote.DashboardSummary
import com.example.intapp.data.remote.IntApiService
import com.example.intapp.data.remote.RetrofitClient
import com.example.intapp.data.remote.requireSuccess

class DashboardRepository(private val api: IntApiService = RetrofitClient.apiService) {
    suspend fun loadSummary(): Result<DashboardSummary> = runCatching { api.getDashboardSummary().requireSuccess() }
}
