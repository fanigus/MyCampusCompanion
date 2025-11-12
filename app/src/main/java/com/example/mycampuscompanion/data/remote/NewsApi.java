package com.example.mycampuscompanion.data.remote;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.GET;

public interface NewsApi {
    // Demo endpoint; replace by your real HTTPS backend when available
    @GET("posts")
    Call<List<NewsDto>> getNews();
}
