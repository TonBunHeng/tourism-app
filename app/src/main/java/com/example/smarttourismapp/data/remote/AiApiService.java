package com.example.smarttourismapp.data.remote;

import com.example.smarttourismapp.data.remote.requests.AiChatRequest;
import com.example.smarttourismapp.data.remote.response.AiChatResponseData;
import com.example.smarttourismapp.data.remote.response.AiSuggestionsResponse;
import com.example.smarttourismapp.data.remote.response.ApiResponse;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;

public interface AiApiService {
    @POST("api/chat")
    Call<ApiResponse<AiChatResponseData>> sendAiChat(@Body AiChatRequest request);

    @GET("api/suggestions")
    Call<AiSuggestionsResponse> getAiSuggestions();
}
