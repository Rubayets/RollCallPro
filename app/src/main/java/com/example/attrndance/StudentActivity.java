package com.example.attrndance;
import android.annotation.SuppressLint;
import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.view.MenuItem;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class StudentActivity extends AppCompatActivity {
    private String className;
    private String subjectName;
    private StudentAdapter adapter;
    private RecyclerView.LayoutManager layoutManager;
    private ArrayList<StudentItem> studentItems = new ArrayList<>();
    private DbHelper dbHelper;
    private long cid;
    private MyCalendar calendar;
    private TextView subtitle;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_student);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        calendar = new MyCalendar();
        dbHelper = new DbHelper(this);

        // Receiving the Intent data
        Intent intent = getIntent();
        className = intent.getStringExtra("className");
        subjectName = intent.getStringExtra("subjectName");
        int position1 = intent.getIntExtra("position", -1);
        cid = intent.getLongExtra("cid", -1);

        setToolbar();
        loadData();

        RecyclerView recyclerView = findViewById(R.id.student_recycler);
        recyclerView.setHasFixedSize(true);
        layoutManager = new LinearLayoutManager(this);
        recyclerView.setLayoutManager(layoutManager);
        adapter = new StudentAdapter(this, studentItems);
        recyclerView.setAdapter(adapter);
        adapter.setOnItemClickListener(position -> changeStatus(position));
        loadStatusData();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }

    private void loadData() {
        executor.execute(() -> {
            ArrayList<StudentItem> tempList = new ArrayList<>();
            try (Cursor cursor = dbHelper.getStudentTable(cid)) {
                while (cursor.moveToNext()) {
                    @SuppressLint("Range") long sid = cursor.getLong(cursor.getColumnIndex(DbHelper.S_ID));
                    @SuppressLint("Range") int roll = cursor.getInt(cursor.getColumnIndex(DbHelper.STUDENT_ROLL_KEY));
                    @SuppressLint("Range") String name = cursor.getString(cursor.getColumnIndex(DbHelper.STUDENT_NAME_KEY));
                    tempList.add(new StudentItem(sid, roll, name));
                }
            }

            runOnUiThread(() -> {
                studentItems.clear();
                studentItems.addAll(tempList);
                adapter.notifyDataSetChanged();
                loadStatusData();
            });
        });
    }

    private void changeStatus(int position) {
        String status = studentItems.get(position).getStatus();
        status = status.equals("P") ? "A" : "P";
        studentItems.get(position).setStatus(status);
        adapter.notifyItemChanged(position);
    }

    private void setToolbar() {
        Toolbar toolbar = findViewById(R.id.toolbar);
        TextView title = toolbar.findViewById(R.id.title_toolbar);
        subtitle = toolbar.findViewById(R.id.subtitle_toolbar);
        ImageButton back = toolbar.findViewById(R.id.back);
        ImageButton save = toolbar.findViewById(R.id.save);
        save.setOnClickListener(v -> saveStatus());

        title.setText(className);
        subtitle.setText(subjectName + " | " + calendar.getDate());

        back.setOnClickListener(v -> onBackPressed());
        toolbar.inflateMenu(R.menu.student_menu);
        toolbar.setOnMenuItemClickListener(this::onMenuItemClick);
    }

    // Save the Status
    private void saveStatus() {
        boolean statusChanged = false;
        for (StudentItem studentItem : studentItems) {
            String status = studentItem.getStatus();
            if (!status.equalsIgnoreCase("P")) status = "A";

            long value = dbHelper.addStatus(studentItem.getSid(), cid, calendar.getDate(), status);

            if (value == -1) {
                dbHelper.updateStatus(studentItem.getSid(), calendar.getDate(), status);
            }
            statusChanged = true; // flag to show toast
        }

        if (statusChanged) {
            Toast.makeText(this, "Status saved!", Toast.LENGTH_SHORT).show();
        }
    }

    // Load Status Data for all students
    @SuppressLint("NotifyDataSetChanged")
    private void loadStatusData() {
        for (StudentItem studentItem : studentItems) {
            String status = dbHelper.getStatus(studentItem.getSid(), calendar.getDate());
            if (status != null) {
                studentItem.setStatus(status);
            }
        }
        adapter.notifyDataSetChanged();
    }

    private boolean onMenuItemClick(MenuItem menuItem) {
        if (menuItem.getItemId() == R.id.add_student) {
            showAddStudentDialog();
        } else if (menuItem.getItemId() == R.id.show_Calendar) {
            showCalendar();
        }
        // Attendance sheet
        else if (menuItem.getItemId() == R.id.show_attendance_sheet) {
            openSheetList();
        }
        return true;
    }

    // Open Sheet List Activity
    private void openSheetList() {
        long[] idArray = new long[studentItems.size()];
        int[] rollArray = new int[studentItems.size()];
        String[] nameArray = new String[studentItems.size()];

        for (int i = 0; i < idArray.length; i++) {
            idArray[i] = studentItems.get(i).getSid();
        }
        for (int i = 0; i < rollArray.length; i++) {
            rollArray[i] = studentItems.get(i).getRoll();
        }
        for (int i = 0; i < nameArray.length; i++) {
            nameArray[i] = studentItems.get(i).getName();
        }

        Intent intent = new Intent(this, SheetListActivity.class);
        intent.putExtra("cid", cid);
        intent.putExtra("idArray", idArray);
        intent.putExtra("rollArray", rollArray);
        intent.putExtra("nameArray", nameArray);
        startActivity(intent);
    }

    private void showCalendar() {
        calendar.setOnCalendarOkClickListener(this::onCalendarOKClicked);
        calendar.show(getSupportFragmentManager(), "MyCalendar");
    }

    @SuppressLint("SetTextI18n")
    private void onCalendarOKClicked(int year, int month, int day) {
        calendar.setDate(year, month, day);
        subtitle.setText(subjectName + " | " + calendar.getDate());
        loadStatusData();
    }

    private void showAddStudentDialog() {
        MyDialog dialog = new MyDialog();
        dialog.show(getSupportFragmentManager(), MyDialog.STUDENT_ADD_DIALOG);
        dialog.setListener(this::addStudent);
    }

    private void addStudent(String roll_string, String name) {
        executor.execute(() -> {
            try {
                int roll = Integer.parseInt(roll_string);
                long sid = dbHelper.addStudent(cid, roll, name);

                runOnUiThread(() -> {
                    if (sid != -1) {
                        studentItems.add(new StudentItem(sid, roll, name));
                        adapter.notifyItemInserted(studentItems.size() - 1);
                    } else {
                        Toast.makeText(this, "Failed to add student", Toast.LENGTH_SHORT).show();
                    }
                });
            } catch (NumberFormatException e) {
                runOnUiThread(() -> Toast.makeText(this, "Invalid roll number", Toast.LENGTH_SHORT).show());
            }
        });
    }
}
