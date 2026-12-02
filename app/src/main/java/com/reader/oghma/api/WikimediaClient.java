package com.reader.oghma.api;

import java.util.concurrent.TimeUnit;

import okhttp3.HttpUrl;
import okhttp3.OkHttpClient;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Retrofit;
import retrofit2.http.GET;
import retrofit2.http.Streaming;
import retrofit2.http.Url;

public final class WikimediaClient {
    private static final Api API = new Retrofit.Builder()
            .baseUrl("https://ws-export.wmcloud.org/")
            .client(new OkHttpClient.Builder()
                    .connectTimeout(15, TimeUnit.SECONDS)
                    .readTimeout(45, TimeUnit.SECONDS)
                    .callTimeout(60, TimeUnit.SECONDS)
                    .addInterceptor(chain -> chain.proceed(chain.request().newBuilder()
                            .header("User-Agent", "Oghma/1.0 (+https://github.com/laksh-jain3103/Oghma)")
                            .build()))
                    .build())
            .build()
            .create(Api.class);

    public interface Api {
        @Streaming
        @GET
        Call<ResponseBody> download(@Url String url);
    }

    private WikimediaClient() {
    }

    public static String exportUrl(String page) {
        return exportUrl("en", page);
    }

    public static String exportUrl(String language, String page) {
        return HttpUrl.get("https://ws-export.wmcloud.org/").newBuilder()
                .addQueryParameter("lang", language)
                .addQueryParameter("page", page)
                .addQueryParameter("format", "epub-3")
                .addQueryParameter("images", "false")
                .build()
                .toString();
    }

    public static Call<ResponseBody> download(String url) {
        return API.download(url);
    }
}
