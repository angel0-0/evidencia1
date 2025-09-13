package com.angel.minipokedexui;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import com.bumptech.glide.Glide;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import java.util.Random;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity"; // Tag para logs

    private EditText etQuery;
    private Button btnSearch, btnClear;
    private ImageButton btnRandom;
    private CheckBox cbShiny;
    private ToggleButton tgSpriteArtwork;
    private RadioGroup rgSide;
    private RadioButton rbFront, rbBack;
    private Switch swDetails;
    private ImageView ivPokemon;
    private TextView tvBasic, tvDetails;
    private ProgressBar progressBar;

    private PokeApi pokeApi;
    private PokemonResponse currentPokemon;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        initViews();
        initApi();
        setupListeners();
    }

    private void initViews() {
        etQuery = findViewById(R.id.etQuery);
        btnSearch = findViewById(R.id.btnSearch);
        btnClear = findViewById(R.id.btnClear);
        btnRandom = findViewById(R.id.btnRandom);
        cbShiny = findViewById(R.id.cbShiny);
        tgSpriteArtwork = findViewById(R.id.tgSpriteArtwork);
        rgSide = findViewById(R.id.rgSide);
        rbFront = findViewById(R.id.rbFront);
        rbBack = findViewById(R.id.rbBack);
        swDetails = findViewById(R.id.swDetails);
        ivPokemon = findViewById(R.id.ivPokemon);
        tvBasic = findViewById(R.id.tvBasic);
        tvDetails = findViewById(R.id.tvDetails);
        progressBar = findViewById(R.id.progressBar);
    }

    private void initApi() {
        pokeApi = ApiClient.getPokeApi();
    }

    private boolean isNetworkAvailable() {
        ConnectivityManager connectivityManager = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        NetworkInfo activeNetworkInfo = connectivityManager.getActiveNetworkInfo();
        return activeNetworkInfo != null && activeNetworkInfo.isConnected();
    }

    private void setupListeners() {
        btnSearch.setOnClickListener(v -> {
            String query = etQuery.getText().toString().trim().toLowerCase();
            if (!query.isEmpty()) {
                searchPokemon(query);
            } else {
                Toast.makeText(this, "Ingresa un nombre o ID", Toast.LENGTH_SHORT).show();
            }
        });

        btnRandom.setOnClickListener(v -> {
            int randomId = new Random().nextInt(1010) + 1; // Pokémon del 1 al 1010
            searchPokemon(String.valueOf(randomId));
        });

        btnClear.setOnClickListener(v -> clearAll());

        // Listeners para actualizar imagen cuando cambian las opciones
        cbShiny.setOnCheckedChangeListener((buttonView, isChecked) -> updatePokemonImage());
        tgSpriteArtwork.setOnCheckedChangeListener((buttonView, isChecked) -> {
            updatePokemonImage();
            // Deshabilitar RadioButtons cuando está en Artwork
            rbFront.setEnabled(!isChecked);
            rbBack.setEnabled(!isChecked);
            if (isChecked) {
                rbFront.setChecked(true); // Artwork solo tiene frente
            }
        });
        rgSide.setOnCheckedChangeListener((group, checkedId) -> updatePokemonImage());

        swDetails.setOnCheckedChangeListener((buttonView, isChecked) -> {
            tvDetails.setVisibility(isChecked ? View.VISIBLE : View.GONE);
        });
    }

    private void searchPokemon(String nameOrId) {
        if (!isNetworkAvailable()) {
            Toast.makeText(this, "No hay conexión a internet", Toast.LENGTH_SHORT).show();
            return;
        }

        progressBar.setVisibility(View.VISIBLE);
        btnSearch.setEnabled(false);
        btnRandom.setEnabled(false);

        Call<PokemonResponse> call = pokeApi.getPokemon(nameOrId);
        call.enqueue(new Callback<PokemonResponse>() {
            @Override
            public void onResponse(Call<PokemonResponse> call, Response<PokemonResponse> response) {
                progressBar.setVisibility(View.GONE);
                btnSearch.setEnabled(true);
                btnRandom.setEnabled(true);

                if (response.isSuccessful() && response.body() != null) {
                    currentPokemon = response.body();
                    Log.d(TAG, "Pokémon encontrado: " + currentPokemon.name);
                    if (currentPokemon.sprites != null && currentPokemon.sprites.other != null && currentPokemon.sprites.other.official_artwork != null) {
                        Log.d(TAG, "Artwork default URL: " + currentPokemon.sprites.other.official_artwork.front_default);
                        Log.d(TAG, "Artwork shiny URL: " + currentPokemon.sprites.other.official_artwork.front_shiny);
                    } else {
                        Log.d(TAG, "Artwork URLs no disponibles en la respuesta.");
                    }
                    displayPokemon();
                } else {
                    if (response.code() == 404) {
                        Toast.makeText(MainActivity.this, "Pokémon no encontrado", Toast.LENGTH_SHORT).show();
                        clearPokemonData();
                    } else {
                        Toast.makeText(MainActivity.this, "Error al buscar Pokémon: " + response.code(), Toast.LENGTH_SHORT).show();
                    }
                }
            }

            @Override
            public void onFailure(Call<PokemonResponse> call, Throwable t) {
                progressBar.setVisibility(View.GONE);
                btnSearch.setEnabled(true);
                btnRandom.setEnabled(true);
                Log.e(TAG, "Error en la llamada a la API", t);
                if (!isNetworkAvailable()) {
                    Toast.makeText(MainActivity.this, "Error de conexión: Verifica tu conexión a internet", Toast.LENGTH_LONG).show();
                } else {
                    Toast.makeText(MainActivity.this, "Error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private void displayPokemon() {
        if (currentPokemon == null) return;

        // Información básica
        String basicInfo = String.format("%s (#%d)",
                capitalize(currentPokemon.name), currentPokemon.id);
        tvBasic.setText(basicInfo);

        // Detalles
        StringBuilder details = new StringBuilder();
        details.append("Peso: ").append(currentPokemon.weight / 10.0).append(" kg\n");

        if (currentPokemon.types != null && currentPokemon.types.length > 0) {
            details.append("Tipo(s): ");
            for (int i = 0; i < currentPokemon.types.length; i++) {
                details.append(capitalize(currentPokemon.types[i].type.name));
                if (i < currentPokemon.types.length - 1) details.append(", ");
            }
            details.append("\n");
        }

        if (currentPokemon.abilities != null && currentPokemon.abilities.length > 0) {
            details.append("Habilidades: ");
            for (int i = 0; i < currentPokemon.abilities.length; i++) {
                details.append(capitalize(currentPokemon.abilities[i].ability.name));
                if (i < currentPokemon.abilities.length - 1) details.append(", ");
            }
        }

        tvDetails.setText(details.toString());

        // Actualizar imagen
        updatePokemonImage();
    }

    private void updatePokemonImage() {
        if (currentPokemon == null || currentPokemon.sprites == null) {
            Log.d(TAG, "updatePokemonImage: currentPokemon o sprites es null, seteando placeholder.");
            ivPokemon.setImageResource(R.drawable.ic_launcher_foreground); // Fallback if no current pokemon
            return;
        }

        String imageUrl = null;
        boolean isShiny = cbShiny.isChecked();
        boolean isArtwork = tgSpriteArtwork.isChecked();
        boolean isFront = rbFront.isChecked();

        Log.d(TAG, "updatePokemonImage: Shiny=" + isShiny + ", Artwork=" + isArtwork + ", Front=" + isFront);

        if (isArtwork) {
            Log.d(TAG, "updatePokemonImage: Intentando cargar Artwork.");
            if (currentPokemon.sprites.other != null &&
                    currentPokemon.sprites.other.official_artwork != null) {
                PokemonResponse.Sprites.Other.OfficialArtwork artwork = currentPokemon.sprites.other.official_artwork;
                Log.d(TAG, "Artwork URLs: Default='" + artwork.front_default + "', Shiny='" + artwork.front_shiny + "'");
                if (isShiny) {
                    imageUrl = artwork.front_shiny;
                    if (imageUrl == null || imageUrl.isEmpty()) {
                        Log.d(TAG, "Artwork Shiny no disponible o vacío, usando Default como fallback.");
                        imageUrl = artwork.front_default;
                    }
                } else {
                    imageUrl = artwork.front_default;
                }
            } else {
                Log.d(TAG, "updatePokemonImage: official_artwork es null.");
            }
        } else {
            Log.d(TAG, "updatePokemonImage: Intentando cargar Sprite.");
            if (isFront) {
                imageUrl = isShiny ?
                        currentPokemon.sprites.front_shiny :
                        currentPokemon.sprites.front_default;
            } else {
                imageUrl = isShiny ?
                        currentPokemon.sprites.back_shiny :
                        currentPokemon.sprites.back_default;
            }
        }

        Log.d(TAG, "updatePokemonImage: URL de imagen seleccionada: " + imageUrl);

        if (imageUrl != null && !imageUrl.isEmpty()) {
            Glide.with(this)
                    .load(imageUrl)
                    .placeholder(R.drawable.ic_launcher_foreground) // Consider creating a specific placeholder
                    .error(R.drawable.ic_launcher_foreground) // Consider creating a specific error drawable
                    .into(ivPokemon);
        } else {
            Log.d(TAG, "updatePokemonImage: imageUrl es null o vacío, seteando placeholder y mostrando Toast.");
            ivPokemon.setImageResource(R.drawable.ic_launcher_foreground); // Fallback if no image URL
            Toast.makeText(this, "Imagen no disponible para la selección actual", Toast.LENGTH_SHORT).show();
        }
    }

    private void clearPokemonData() {
        tvBasic.setText("Nombre / ID");
        tvDetails.setText("Detalles (tipo, peso, habilidades...)");
        tvDetails.setVisibility(View.GONE);
        ivPokemon.setImageResource(R.drawable.ic_launcher_foreground); // Use a consistent placeholder

        cbShiny.setChecked(false);
        tgSpriteArtwork.setChecked(false);
        rbFront.setChecked(true);
        swDetails.setChecked(false);
        rbFront.setEnabled(true);
        rbBack.setEnabled(true);

        currentPokemon = null;
        Log.d(TAG, "clearPokemonData: Datos del Pokémon limpiados.");
    }

    private void clearAll() {
        etQuery.setText("");
        clearPokemonData();
        Log.d(TAG, "clearAll: Todo limpiado.");
    }

    private String capitalize(String str) {
        if (str == null || str.isEmpty()) return str;
        return str.substring(0, 1).toUpperCase() + str.substring(1);
    }
}
