package com.example.attrndance;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.util.Log;
import android.view.MenuItem;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.ArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {
    FloatingActionButton fab;
    RecyclerView recyclerView;
    ClassAdapter classAdapter;
    RecyclerView.LayoutManager layoutManager;
    ArrayList<ClassItem> classItems = new ArrayList<>();
    Toolbar toolbar;
    DbHelper dbHelper;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        // Setting up Edge-to-edge for status bar insets
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        dbHelper = new DbHelper(this);

        fab = findViewById(R.id.fab_main);
        fab.setOnClickListener(v -> showDialog());

        // Initializing RecyclerView
        recyclerView = findViewById(R.id.recyclerview);
        recyclerView.setHasFixedSize(true);
        layoutManager = new LinearLayoutManager(this);
        recyclerView.setLayoutManager(layoutManager);
        classAdapter = new ClassAdapter(this, classItems);
        recyclerView.setAdapter(classAdapter);
        classAdapter.setOnItemClickListener(this::gotoItemActivity);

        // Setting up toolbar
        setToolbar();

        // Load data from the database
        loadData();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadData();  // Reload data when coming back to the activity
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }

    // Load data method with improvements and logs
    @SuppressLint("NotifyDataSetChanged")
    private void loadData() {
        executor.execute(() -> {
            ArrayList<ClassItem> tempList = new ArrayList<>();
            try (Cursor cursor = dbHelper.getClassTable()) {  // Assuming dbHelper.getClassTable() retrieves class data
                if (cursor != null) {
                    while (cursor.moveToNext()) {
                        @SuppressLint("Range") int id = cursor.getInt(cursor.getColumnIndex(DbHelper.C_ID));
                        @SuppressLint("Range") String className = cursor.getString(cursor.getColumnIndex(DbHelper.CLASS_NAME_KEY));
                        @SuppressLint("Range") String subjectName = cursor.getString(cursor.getColumnIndex(DbHelper.SUBJECT_NAME_KEY));

                        // Debug log to check if data is being loaded
                        Log.d("DbHelper", "Loaded Class: " + className + " - " + subjectName);  // Debug log

                        tempList.add(new ClassItem(id, className, subjectName));
                    }
                }
            } catch (Exception e) {
                Log.e("DbHelper", "Error loading data: " + e.getMessage());
            }

            // Updating the RecyclerView on the main thread
            runOnUiThread(() -> {
                classItems.clear();
                classItems.addAll(tempList);
                classAdapter.notifyDataSetChanged();

                // Ensure RecyclerView is visible if data is loaded
                recyclerView.setVisibility(View.VISIBLE);

                // If no data is found, show a Toast or some other UI feedback
                if (classItems.isEmpty()) {
                    Toast.makeText(MainActivity.this, "No classes found", Toast.LENGTH_SHORT).show();
                }
            });
        });
    }

    @SuppressLint("SetTextI18n")
    private void setToolbar() {
        toolbar = findViewById(R.id.toolbar);
        TextView title = toolbar.findViewById(R.id.title_toolbar);
        TextView subtitle = toolbar.findViewById(R.id.subtitle_toolbar);
        ImageButton back = toolbar.findViewById(R.id.back);
        ImageButton save = toolbar.findViewById(R.id.save);

        title.setText("Attendance App");
        subtitle.setVisibility(View.GONE);
        back.setVisibility(View.INVISIBLE);
        save.setVisibility(View.INVISIBLE);
    }

    private void gotoItemActivity(int position) {
        Intent intent = new Intent(this, StudentActivity.class);
        intent.putExtra("className", classItems.get(position).getClassName());
        intent.putExtra("subjectName", classItems.get(position).getSubjectName());
        intent.putExtra("position", position);
        intent.putExtra("cid", classItems.get(position).getCid());
        startActivity(intent);
    }

    private void showDialog() {
        MyDialog dialog = new MyDialog();
        dialog.show(getSupportFragmentManager(), MyDialog.CLASS_ADD_DIALOG);
        dialog.setListener(this::addClass);
    }

    private void addClass(String className, String subjectName) {
        if (className == null || className.isEmpty() || subjectName == null || subjectName.isEmpty()) {
            Toast.makeText(this, "Class name and subject name cannot be empty", Toast.LENGTH_SHORT).show();
            return;
        }

        executor.execute(() -> {
            long result = dbHelper.addClass(className, subjectName);

            // Check insert result and log
            if (result == -1) {
                Log.e("DbHelper", "Failed to add class");
            } else {
                Log.d("DbHelper", "Class added successfully with ID: " + result);
            }

            runOnUiThread(() -> {
                if (result != -1) {
                    classItems.add(new ClassItem(result, className, subjectName));
                    classAdapter.notifyItemInserted(classItems.size() - 1);
                    Toast.makeText(this, "Class added successfully", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(this, "Class already exists", Toast.LENGTH_SHORT).show();
                }
            });
        });
    }

    @Override
    public boolean onContextItemSelected(@NonNull MenuItem item) {
        switch (item.getItemId()) {
            case 0:
                showUpdateDiagonal(item.getGroupId());
                break;
            case 1:
                deleteClass(item.getGroupId());
        }
        return super.onContextItemSelected(item);
    }

    private void showUpdateDiagonal(int position) {
        MyDialog dialog = new MyDialog();
        dialog.show(getSupportFragmentManager(), MyDialog.CLASS_UPDATE_DIALOG);
        dialog.setListener((className, subjectName) -> updateClass(position, className, subjectName));
    }

    private void updateClass(int position, String className, String subjectName) {
        if (className == null || className.isEmpty() || subjectName == null || subjectName.isEmpty()) {
            Toast.makeText(this, "Class name and subject name cannot be empty", Toast.LENGTH_SHORT).show();
            return;
        }

        executor.execute(() -> {
            long result = dbHelper.updateClass(classItems.get(position).getCid(), className, subjectName);
            runOnUiThread(() -> {
                if (result > 0) {
                    classItems.get(position).setClassName(className);
                    classItems.get(position).setSubjectName(subjectName);
                    classAdapter.notifyItemChanged(position);
                    Toast.makeText(this, "Class updated successfully", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(this, "Failed to update class", Toast.LENGTH_SHORT).show();
                }
            });
        });
    }

    private void deleteClass(int position) {
        executor.execute(() -> {
            dbHelper.deleteClass(classItems.get(position).getCid());
            runOnUiThread(() -> {
                classItems.remove(position);
                classAdapter.notifyItemRemoved(position);
                Toast.makeText(this, "Class deleted successfully", Toast.LENGTH_SHORT).show();
            });
        });
    }
}
