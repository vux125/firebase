package com.example.firebase;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private FirebaseStorage storage;

    private View loginLayout, registerLayout, dashboardLayout, menuLayout, pageMovies, pageTickets;
    private EditText etEmail, etPassword, etRegEmail, etRegPassword;
    private TextView tvToolbarTitle, tvUserEmail;
    private ImageView ivUserProfile;
    private RecyclerView rvMovies, rvTickets;
    private Toolbar toolbar;

    private ActivityResultLauncher<String> mGetContent;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        storage = FirebaseStorage.getInstance();

        // Bind Views
        loginLayout = findViewById(R.id.loginLayout);
        registerLayout = findViewById(R.id.registerLayout);
        dashboardLayout = findViewById(R.id.dashboardLayout);
        menuLayout = findViewById(R.id.menuLayout);
        pageMovies = findViewById(R.id.pageMovies);
        pageTickets = findViewById(R.id.pageTickets);
        
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        etRegEmail = findViewById(R.id.etRegEmail);
        etRegPassword = findViewById(R.id.etRegPassword);
        
        tvToolbarTitle = findViewById(R.id.tvToolbarTitle);
        tvUserEmail = findViewById(R.id.tvUserEmail);
        ivUserProfile = findViewById(R.id.ivUserProfile);
        toolbar = findViewById(R.id.toolbar);
        
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        }

        rvMovies = findViewById(R.id.rvMovies);
        rvTickets = findViewById(R.id.rvTickets);
        rvMovies.setLayoutManager(new LinearLayoutManager(this));
        rvTickets.setLayoutManager(new LinearLayoutManager(this));

        // Event Listeners
        findViewById(R.id.btnLogin).setOnClickListener(v -> loginWithEmail());
        findViewById(R.id.btnRegister).setOnClickListener(v -> registerWithEmail());
        findViewById(R.id.btnLoginAnon).setOnClickListener(v -> loginAnonymously());
        findViewById(R.id.btnGoToRegister).setOnClickListener(v -> showRegisterPage());
        findViewById(R.id.btnGoToLogin).setOnClickListener(v -> showLoginPage());
        
        findViewById(R.id.btnLogout).setOnClickListener(v -> logout());
        findViewById(R.id.cardMovies).setOnClickListener(v -> showMoviesPage());
        findViewById(R.id.cardTickets).setOnClickListener(v -> showTicketsPage());

        // Profile Image Click
        ivUserProfile.setOnClickListener(v -> mGetContent.launch("image/*"));

        // Image Picker Launcher
        mGetContent = registerForActivityResult(new ActivityResultContracts.GetContent(),
                uri -> {
                    if (uri != null) {
                        uploadImageToFirebase(uri);
                    }
                });

        // Handle System Back Button
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (dashboardLayout.getVisibility() == View.VISIBLE) {
                    if (menuLayout.getVisibility() == View.GONE) {
                        showMenu();
                    } else {
                        setEnabled(false);
                        getOnBackPressedDispatcher().onBackPressed();
                    }
                } else if (registerLayout.getVisibility() == View.VISIBLE) {
                    showLoginPage();
                } else {
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                }
            }
        });

        updateUI();
        initData();
    }

    private void uploadImageToFirebase(Uri fileUri) {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) return;

        Toast.makeText(this, "Uploading image...", Toast.LENGTH_SHORT).show();
        StorageReference fileRef = storage.getReference().child("profile_pics/" + user.getUid() + ".jpg");

        fileRef.putFile(fileUri).addOnSuccessListener(taskSnapshot -> {
            fileRef.getDownloadUrl().addOnSuccessListener(uri -> {
                String downloadUrl = uri.toString();
                // Save URL to Firestore
                db.collection("users").document(user.getUid())
                        .update("profileImageUrl", downloadUrl)
                        .addOnSuccessListener(v -> {
                            Toast.makeText(MainActivity.this, "Profile updated!", Toast.LENGTH_SHORT).show();
                            ivUserProfile.setImageURI(fileUri); // Temporary local update
                        });
            });
        }).addOnFailureListener(e -> Toast.makeText(this, "Upload failed: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    private void loginWithEmail() {
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString().trim();
        if (TextUtils.isEmpty(email) || TextUtils.isEmpty(password)) return;

        mAuth.signInWithEmailAndPassword(email, password).addOnCompleteListener(this, task -> {
            if (task.isSuccessful()) updateUI();
            else Toast.makeText(this, "Login Failed", Toast.LENGTH_SHORT).show();
        });
    }

    private void registerWithEmail() {
        String email = etRegEmail.getText().toString().trim();
        String password = etRegPassword.getText().toString().trim();
        if (TextUtils.isEmpty(email) || TextUtils.isEmpty(password)) return;

        mAuth.createUserWithEmailAndPassword(email, password).addOnCompleteListener(this, task -> {
            if (task.isSuccessful()) {
                saveUserToFirestore(task.getResult().getUser());
                updateUI();
            }
        });
    }

    private void loginAnonymously() {
        mAuth.signInAnonymously().addOnCompleteListener(this, task -> {
            if (task.isSuccessful()) {
                saveUserToFirestore(task.getResult().getUser());
                updateUI();
            }
        });
    }

    private void showRegisterPage() {
        loginLayout.setVisibility(View.GONE);
        registerLayout.setVisibility(View.VISIBLE);
        dashboardLayout.setVisibility(View.GONE);
    }

    private void showLoginPage() {
        loginLayout.setVisibility(View.VISIBLE);
        registerLayout.setVisibility(View.GONE);
        dashboardLayout.setVisibility(View.GONE);
    }

    private void logout() {
        mAuth.signOut();
        updateUI();
    }

    private void updateUI() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user != null) {
            loginLayout.setVisibility(View.GONE);
            registerLayout.setVisibility(View.GONE);
            dashboardLayout.setVisibility(View.VISIBLE);
            tvUserEmail.setText(user.getEmail() != null ? user.getEmail() : "Anonymous User");
            showMenu();
            askNotificationPermission();
        } else {
            showLoginPage();
        }
    }

    private void showMenu() {
        tvToolbarTitle.setText("Movie App Home");
        menuLayout.setVisibility(View.VISIBLE);
        pageMovies.setVisibility(View.GONE);
        pageTickets.setVisibility(View.GONE);
        if (getSupportActionBar() != null) getSupportActionBar().setDisplayHomeAsUpEnabled(false);
    }

    private void showMoviesPage() {
        tvToolbarTitle.setText("Browse Movies");
        menuLayout.setVisibility(View.GONE);
        pageMovies.setVisibility(View.VISIBLE);
        if (getSupportActionBar() != null) getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        loadMovies();
    }

    private void showTicketsPage() {
        tvToolbarTitle.setText("My Tickets");
        menuLayout.setVisibility(View.GONE);
        pageTickets.setVisibility(View.VISIBLE);
        if (getSupportActionBar() != null) getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        loadTickets();
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            showMenu();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void loadMovies() {
        db.collection("movies").get().addOnSuccessListener(queryDocumentSnapshots -> {
            List<Movie> movies = new ArrayList<>();
            for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                Movie movie = doc.toObject(Movie.class);
                movie.setId(doc.getId());
                movies.add(movie);
            }
            rvMovies.setAdapter(new MovieAdapter(movies));
        });
    }

    private void loadTickets() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) return;
        db.collection("tickets").whereEqualTo("userId", user.getUid()).get().addOnSuccessListener(queryDocumentSnapshots -> {
            List<Ticket> tickets = new ArrayList<>();
            for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                tickets.add(doc.toObject(Ticket.class));
            }
            rvTickets.setAdapter(new TicketAdapter(tickets));
        });
    }

    private void bookMovie(Movie movie) {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) return;
        String ticketId = UUID.randomUUID().toString();
        db.collection("showtimes").whereEqualTo("movieId", movie.getId()).limit(1).get().addOnSuccessListener(showDocs -> {
            String time = !showDocs.isEmpty() ? showDocs.getDocuments().get(0).getString("time") : "20:00 PM";
            Ticket ticket = new Ticket(ticketId, user.getUid(), movie.getId(), movie.getTitle(), time, "Seat " + (int)(Math.random() * 50 + 1));
            db.collection("tickets").document(ticketId).set(ticket).addOnSuccessListener(aVoid -> {
                Toast.makeText(this, "Booked: " + movie.getTitle(), Toast.LENGTH_SHORT).show();
                showTicketsPage();
            });
        });
    }

    private void saveUserToFirestore(FirebaseUser user) {
        if (user == null) return;
        Map<String, Object> data = new HashMap<>();
        data.put("uid", user.getUid());
        data.put("email", user.getEmail());
        db.collection("users").document(user.getUid()).set(data);
    }

    private void askNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.POST_NOTIFICATIONS}, 101);
            }
        }
    }

    private void initData() {
        db.collection("movies").limit(1).get().addOnSuccessListener(docs -> {
            if (docs.isEmpty()) {
                Movie m = new Movie("m1", "Deadpool & Wolverine", "Action", "", "Action");
                db.collection("movies").document("m1").set(m);
            }
        });
    }

    // Adapters (MovieAdapter and TicketAdapter classes remain the same as before)
    private class MovieAdapter extends RecyclerView.Adapter<MovieAdapter.MovieVH> {
        private List<Movie> list;
        public MovieAdapter(List<Movie> list) { this.list = list; }
        @NonNull @Override public MovieVH onCreateViewHolder(@NonNull ViewGroup p, int t) {
            return new MovieVH(LayoutInflater.from(p.getContext()).inflate(R.layout.item_movie, p, false));
        }
        @Override public void onBindViewHolder(@NonNull MovieVH h, int p) {
            Movie m = list.get(p);
            h.t.setText(m.getTitle());
            h.g.setText(m.getGenre());
            h.b.setOnClickListener(v -> bookMovie(m));
        }
        @Override public int getItemCount() { return list.size(); }
        class MovieVH extends RecyclerView.ViewHolder {
            TextView t, g; Button b;
            public MovieVH(View v) { super(v); t = v.findViewById(R.id.tvMovieTitle); g = v.findViewById(R.id.tvMovieGenre); b = v.findViewById(R.id.btnBookItem); }
        }
    }

    private class TicketAdapter extends RecyclerView.Adapter<TicketAdapter.TicketVH> {
        private List<Ticket> list;
        public TicketAdapter(List<Ticket> list) { this.list = list; }
        @NonNull @Override public TicketVH onCreateViewHolder(@NonNull ViewGroup p, int t) {
            return new TicketVH(LayoutInflater.from(p.getContext()).inflate(R.layout.item_ticket, p, false));
        }
        @Override public void onBindViewHolder(@NonNull TicketVH h, int p) {
            Ticket t = list.get(p);
            h.m.setText(t.getMovieTitle());
            h.ti.setText("🕒 " + t.getShowtime());
            h.s.setText("💺 " + t.getSeat());
        }
        @Override public int getItemCount() { return list.size(); }
        class TicketVH extends RecyclerView.ViewHolder {
            TextView m, ti, s;
            public TicketVH(View v) { super(v); m = v.findViewById(R.id.tvTicketMovie); ti = v.findViewById(R.id.tvTicketTime); s = v.findViewById(R.id.tvTicketSeat); }
        }
    }
}
