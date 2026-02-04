package com.dz.gamezone;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.google.gson.Gson;
import java.util.ArrayList;
import java.util.List;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class DetailsActivity extends AppCompatActivity {

    private TextView txtTitle, txtDesc, txtRating, txtGenre;
    private ImageView imgPoster;
    private Button btnPlay;
    private LinearLayout layoutSeries;
    private Spinner spSeasons;
    private RecyclerView rvEpisodes;
    private ProgressBar pbEpisodes, mainLoading;
    private ApiService api;

    private String currentUrl, currentTitle;
    private List<Movie> seasonList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_details);

        // Init Views
        txtTitle = findViewById(R.id.tv_title);
        txtDesc = findViewById(R.id.tv_description);
        txtRating = findViewById(R.id.tv_rating);
        txtGenre = findViewById(R.id.tv_genre);
        imgPoster = findViewById(R.id.img_poster);
        btnPlay = findViewById(R.id.btn_play);

        layoutSeries = findViewById(R.id.layout_series_content);
        spSeasons = findViewById(R.id.sp_seasons);
        rvEpisodes = findViewById(R.id.rv_episodes);
        pbEpisodes = findViewById(R.id.pb_episodes);
        mainLoading = findViewById(R.id.loading_details);

        rvEpisodes.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));

        currentUrl = getIntent().getStringExtra("url");
        currentTitle = getIntent().getStringExtra("title");
        String logo = getIntent().getStringExtra("logo");

        txtTitle.setText(currentTitle);
        Glide.with(this).load(logo).into(imgPoster);

        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl("https://streamzone.alwaysdata.net/1/")
                .addConverterFactory(GsonConverterFactory.create())
                .build();
        api = retrofit.create(ApiService.class);

        fetchDetails();

        btnPlay.setOnClickListener(v -> playVideo(currentUrl, currentTitle));

        spSeasons.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (seasonList != null && !seasonList.isEmpty()) {
                    if (view instanceof TextView) ((TextView) view).setTextColor(Color.WHITE);
                    fetchEpisodes(seasonList.get(position).pageUrl);
                }
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });
    }

    private void fetchDetails() {
        mainLoading.setVisibility(View.VISIBLE);
        String apiUrl = "scraper_topcinema.php?action=details&url=" + currentUrl;

        api.getMoviesFromUrl(apiUrl).enqueue(new Callback<List<Movie>>() {
            @Override
            public void onResponse(Call<List<Movie>> call, Response<List<Movie>> response) {
                mainLoading.setVisibility(View.GONE);
                if (response.isSuccessful() && response.body() != null && !response.body().isEmpty()) {
                    Movie details = response.body().get(0);
                    txtDesc.setText(details.story);
                    txtRating.setText("⭐ " + details.rating);
                    txtGenre.setText(details.genre);

                    if (details.isSeries && details.seriesUrl != null) {
                        layoutSeries.setVisibility(View.VISIBLE);
                        fetchSeasons(details.seriesUrl);
                    } else {
                        layoutSeries.setVisibility(View.GONE);
                    }
                }
            }
            @Override public void onFailure(Call<List<Movie>> call, Throwable t) { mainLoading.setVisibility(View.GONE); }
        });
    }

    private void fetchSeasons(String seriesUrl) {
        String apiUrl = "scraper_topcinema.php?action=seasons&url=" + seriesUrl;
        api.getMoviesFromUrl(apiUrl).enqueue(new Callback<List<Movie>>() {
            @Override
            public void onResponse(Call<List<Movie>> call, Response<List<Movie>> response) {
                if (response.isSuccessful() && response.body() != null && !response.body().isEmpty()) {
                    seasonList = response.body();
                    ArrayAdapter<Movie> adapter = new ArrayAdapter<>(DetailsActivity.this, android.R.layout.simple_spinner_item, seasonList);
                    adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                    spSeasons.setAdapter(adapter);
                }
            }
            @Override public void onFailure(Call<List<Movie>> call, Throwable t) {}
        });
    }

    private void fetchEpisodes(String seasonUrl) {
        pbEpisodes.setVisibility(View.VISIBLE);
        rvEpisodes.setAdapter(null);
        String apiUrl = "scraper_topcinema.php?action=episodes&url=" + seasonUrl;

        api.getMoviesFromUrl(apiUrl).enqueue(new Callback<List<Movie>>() {
            @Override
            public void onResponse(Call<List<Movie>> call, Response<List<Movie>> response) {
                pbEpisodes.setVisibility(View.GONE);
                if (response.isSuccessful() && response.body() != null) {
                    rvEpisodes.setAdapter(new EpisodeAdapter(response.body()));
                }
            }
            @Override public void onFailure(Call<List<Movie>> call, Throwable t) { pbEpisodes.setVisibility(View.GONE); }
        });
    }

    private void playVideo(String url, String title) {
        Toast.makeText(this, "Loading...", Toast.LENGTH_SHORT).show();
        api.getTopCinemaSources(url).enqueue(new Callback<List<Server>>() {
            @Override
            public void onResponse(Call<List<Server>> call, Response<List<Server>> response) {
                if (response.isSuccessful() && response.body() != null && !response.body().isEmpty()) {
                    List<Server> servers = response.body();
                    if ("webview".equalsIgnoreCase(servers.get(0).type)) {
                        Intent i = new Intent(DetailsActivity.this, WebViewActivity.class);
                        i.putExtra("url", servers.get(0).url);
                        startActivity(i);
                    } else {
                        Intent i = new Intent(DetailsActivity.this, PlayerActivity.class);
                        i.putExtra("servers_json", new Gson().toJson(servers));
                        i.putExtra("url", url);
                        i.putExtra("title", title);
                        startActivity(i);
                    }
                }
            }
            @Override public void onFailure(Call<List<Server>> call, Throwable t) {}
        });
    }

    class EpisodeAdapter extends RecyclerView.Adapter<EpisodeAdapter.Holder> {
        List<Movie> list;
        public EpisodeAdapter(List<Movie> list) { this.list = list; }
        @NonNull @Override public Holder onCreateViewHolder(@NonNull ViewGroup p, int t) {
            View v = getLayoutInflater().inflate(R.layout.item_channel, p, false);
            v.getLayoutParams().width = 320;
            return new Holder(v);
        }
        @Override public void onBindViewHolder(@NonNull Holder h, int i) {
            Movie m = list.get(i);
            h.title.setText(m.name);
            Glide.with(DetailsActivity.this).load(m.logo).placeholder(R.mipmap.ic_launcher).into(h.img);
            h.itemView.setOnClickListener(v -> playVideo(m.pageUrl, m.name));
        }
        @Override public int getItemCount() { return list.size(); }
        class Holder extends RecyclerView.ViewHolder {
            TextView title; ImageView img;
            public Holder(View v) { super(v); title=v.findViewById(R.id.tv_channel_name); img=v.findViewById(R.id.img_channel); }
        }
    }
}