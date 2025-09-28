package com.example.whatsnews.api

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitClient {
    private const val BASE_URL = "https://newsapi.org/v2/"
    private const val API_KEY = "YOUR_API_KEY" // 请替换为您的API密钥

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }

    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(loggingInterceptor)
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val retrofit = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    val newsApiService: NewsApiService = retrofit.create(NewsApiService::class.java)

    // 获取国内新闻
    fun getDomesticNews() = newsApiService.getTopHeadlines("cn", "general", API_KEY)

    // 获取国际新闻
    fun getInternationalNews() = newsApiService.getTopHeadlines("us", "general", API_KEY)

    // 获取体育新闻
    fun getSportsNews() = newsApiService.getTopHeadlines("cn", "sports", API_KEY)
}