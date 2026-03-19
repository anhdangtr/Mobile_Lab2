package com.example.flappybird; // KIỂM TRA ĐÚNG TÊN PACKAGE CỦA BẠN

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.os.Handler;
import android.view.MotionEvent;
import android.view.View;

public class GameView extends View {
    // 1. Khai báo các biến Bitmap
    private Bitmap bird, background, pipeUpper, pipeLower;

    // 2. Định nghĩa kích thước cố định (theo Pixel) - ĐÃ TĂNG 1.5X
    private final int BIRD_SIZE = 210;       // Chim cực TO (từ 140 * 1.5 = 210)
    private final int PIPE_WIDTH = 270;      // Ống BÉO NHẤT (từ 180 * 1.5 = 270)
    private final int PIPE_GAP = 750;        // Khe hở RỘNG (tăng lên 750 để phù hợp chim to)

    // 3. Các biến logic game
    private int birdX, birdY, velocity = 0, gravity = 2; // Giữ nguyên trọng lực
    private int pipeX, pipeUpperY;
    private int screenWidth, screenHeight;
    private boolean isPlaying = false;
    private Handler handler;
    private Runnable runnable;

    public GameView(Context context) {
        super(context);

        // Lấy kích thước màn hình thực tế
        screenWidth = getResources().getDisplayMetrics().widthPixels;
        screenHeight = getResources().getDisplayMetrics().heightPixels;

        // --- BƯỚC A: LOAD VÀ CO GIÃN HÌNH ẢNH ---

        // 1. Load ảnh gốc (Đảm bảo tên file trong drawable là đúng: bird.png, background.png, pipe.png)
        Bitmap birdSrc = BitmapFactory.decodeResource(getResources(), R.drawable.bird);
        Bitmap bgSrc = BitmapFactory.decodeResource(getResources(), R.drawable.background);
        Bitmap pipeSrc = BitmapFactory.decodeResource(getResources(), R.drawable.pipe);

        // 2. Co giãn con chim về kích thước chuẩn MỚI (TO 1.5X)
        bird = Bitmap.createScaledBitmap(birdSrc, BIRD_SIZE, BIRD_SIZE, true);

        // 3. Co giãn ảnh nền: Ép chiều cao bằng chiều cao màn hình để che hết khoảng trắng
        background = Bitmap.createScaledBitmap(bgSrc, screenWidth, screenHeight, true);

        // 4. Tạo 2 ống cống (trên và dưới) từ 1 ảnh gốc
        // Ống dưới: co giãn chiều rộng TO 1.5X, chiều cao bằng 40% màn hình để "ngắn lại"
        pipeLower = Bitmap.createScaledBitmap(pipeSrc, PIPE_WIDTH, (int)(screenHeight * 0.4), true);

        // Ống trên: xoay ngược ống dưới 180 độ
        Matrix matrix = new Matrix();
        matrix.postRotate(180);
        pipeUpper = Bitmap.createBitmap(pipeLower, 0, 0, pipeLower.getWidth(), pipeLower.getHeight(), matrix, true);

        // --- BƯỚC B: KHỞI TẠO LOGIC VỊ TRÍ ---
        birdX = screenWidth / 4; // Chim nằm ở 1/4 màn hình bên trái
        birdY = screenHeight / 2; // Chim nằm giữa chiều cao màn hình

        handler = new Handler();
        runnable = this::invalidate;

        resetPipes();
    }

    private void resetPipes() {
        pipeX = screenWidth;
        // Tính toán vị trí ống trên sao cho khe hở luôn nằm ở vùng giữa màn hình
        int minUpperY = -pipeUpper.getHeight() + 100; // Để lại 1 chút ống ở trên
        int maxUpperY = screenHeight - PIPE_GAP - pipeUpper.getHeight() - 100; // Đảm bảo khe hở không quá sát đáy

        // Tránh lỗi max < min
        if (maxUpperY > minUpperY) {
            pipeUpperY = (int) (Math.random() * (maxUpperY - minUpperY)) + minUpperY;
        } else {
            // Trường hợp màn hình quá nhỏ so với ống to
            pipeUpperY = -pipeUpper.getHeight() + 200;
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        // --- BƯỚC C: VẼ CÁC VẬT THỂ ---

        // 1. Vẽ nền (full màn hình)
        canvas.drawBitmap(background, 0, 0, null);

        if (isPlaying) {
            // Logic di chuyển
            velocity += gravity;
            birdY += velocity;
            pipeX -= 12; // Tăng tốc độ một chút cho cân đối với kích thước to

            // Nếu ống đi hết màn hình, reset lại
            if (pipeX < -PIPE_WIDTH) {
                resetPipes();
            }

            // Logic thua cuộc đơn giản (rơi xuống đất hoặc bay quá cao)
            // Lỗi khi rơi: chạm vào đáy màn hình
            if (birdY > screenHeight - BIRD_SIZE) {
                birdY = screenHeight - BIRD_SIZE; // Giữ chim không bay ra ngoài đáy
                resetGame();
            }

            // Lỗi khi bay quá cao: chạm vào đỉnh màn hình
            if (birdY < 0) {
                birdY = 0; // Giữ chim không bay ra ngoài đỉnh
                resetGame();
            }
        }

        // 2. Vẽ 2 ống cống
        // Vẽ ống trên (dùng ảnh xoay ngược)
        canvas.drawBitmap(pipeUpper, pipeX, pipeUpperY, null);
        // Vẽ ống dưới (dùng ảnh thường, cách PIPE_GAP)
        canvas.drawBitmap(pipeLower, pipeX, pipeUpperY + pipeUpper.getHeight() + PIPE_GAP, null);

        // 3. Vẽ con chim
        canvas.drawBitmap(bird, birdX, birdY, null);

        handler.postDelayed(runnable, 20); // 20ms ~ 50fps
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_DOWN) {
            isPlaying = true;
            velocity = -32; // Nhảy MẠNH HƠN vì chim to nặng hơn (tăng lên 32)
        }
        return true;
    }

    private void resetGame() {
        birdY = screenHeight / 2;
        velocity = 0;
        isPlaying = false;
        resetPipes();
    }
}