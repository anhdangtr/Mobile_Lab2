package com.example.flappybird; // Kiểm tra đúng tên package của bạn

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // 1. Khởi tạo đối tượng GameView
        GameView gameView = new GameView(this);

        // 2. Thiết lập màn hình hiển thị là gameView thay vì R.layout.activity_main
        setContentView(gameView);
    }
}