package com.example.automation;

import org.opencv.core.*;
import org.opencv.imgcodecs.Imgcodecs;
import org.opencv.imgproc.Imgproc;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

public class Main {
    public static void main(String[] args) throws Exception {
        System.loadLibrary(Core.NATIVE_LIBRARY_NAME);

        Rectangle calculatorArea = new Rectangle(18, 15, 493, 917);
        double threshold = 0.95;

        System.out.println("=== Тест 1: 5 + 3 = 8 (ожидается успех) ===");
        try {
            clickOnTemplate(calculatorArea, "template_5.png", threshold);
            clickOnTemplate(calculatorArea, "template_plus.png", threshold);
            clickOnTemplate(calculatorArea, "template_3.png", threshold);
            clickOnTemplate(calculatorArea, "template_equal.png", threshold);
            Thread.sleep(1000);
            find(calculatorArea, "template_8.png", threshold);
            System.out.println("Результат найден. Тест пройден.");
        } catch (Exception e) {
            System.out.println("Ошибка: " + e.getMessage());
            e.printStackTrace();
        }

        System.out.println("\n=== Тест 2: 5 + 4 = 8 (ожидается провал) ===");
        try {
            clickOnTemplate(calculatorArea, "template_5.png", threshold);
            clickOnTemplate(calculatorArea, "template_plus.png", threshold);
            clickOnTemplate(calculatorArea, "template_4.png", threshold);
            clickOnTemplate(calculatorArea, "template_equal.png", threshold);
            Thread.sleep(1000);
            find(calculatorArea, "template_8.png", threshold);
            System.out.println("Ошибка: результат 8 найден, хотя должен быть 9. Тест не пройден.");
        } catch (Exception e) {
            System.out.println("Ожидаемое исключение: " + e.getMessage());
            System.out.println("Тест пройден (результат не соответствует ожидаемому).");
        }
    }

    public static Rect find(Rectangle screenRect, String templateFile, double threshold) throws Exception {
        saveScreen(screenRect.x, screenRect.y, screenRect.width, screenRect.height);
        Mat img = Imgcodecs.imread("screen.png");
        File templateFileOnDisk = getResourceAsFile(templateFile);
        Mat templ = Imgcodecs.imread(templateFileOnDisk.getAbsolutePath());

        int result_cols = img.cols() - templ.cols() + 1;
        int result_rows = img.rows() - templ.rows() + 1;
        Mat result = new Mat(result_rows, result_cols, CvType.CV_32FC1);

        Imgproc.matchTemplate(img, templ, result, Imgproc.TM_CCORR_NORMED);
        Core.MinMaxLocResult mmr = Core.minMaxLoc(result);

        org.opencv.core.Point matchLoc = mmr.maxLoc;
        double bestVal = mmr.maxVal;

        if (bestVal < threshold) {
            throw new Exception(templateFile + " не найден! Лучшее совпадение: " + (bestVal * 100) + "%");
        }

        int absX = screenRect.x + (int) matchLoc.x;
        int absY = screenRect.y + (int) matchLoc.y;
        return new Rect(absX, absY, templ.cols(), templ.rows());
    }

    public static void clickOnTemplate(Rectangle area, String template, double threshold) throws Exception {
        Rect rect = find(area, template, threshold);
        click(rect.Center());
        Thread.sleep(500);
    }

    private static File getResourceAsFile(String resourcePath) throws IOException, URISyntaxException {
        URL resource = Main.class.getClassLoader().getResource(resourcePath);
        if (resource == null) {
            throw new IOException("Ресурс не найден: " + resourcePath);
        }
        if ("file".equals(resource.getProtocol())) {
            return new File(resource.toURI());
        }
        File tempFile = File.createTempFile("opencv_template_", "_" + resourcePath);
        tempFile.deleteOnExit();
        try (InputStream in = resource.openStream()) {
            Files.copy(in, tempFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
        }
        return tempFile;
    }

    public static void move(java.awt.Point p) throws AWTException {
        Robot robot = new Robot();
        robot.mouseMove(p.x, p.y);
    }

    public static void click(java.awt.Point p) throws AWTException {
        Robot robot = new Robot();
        move(p);
        robot.mousePress(InputEvent.BUTTON1_DOWN_MASK);
        robot.mouseRelease(InputEvent.BUTTON1_DOWN_MASK);
    }

    public static void saveScreen(int x, int y, int w, int h) throws Exception {
        Rectangle screenRect = new Rectangle(x, y, w, h);
        BufferedImage capture = new Robot().createScreenCapture(screenRect);
        File imageFile = new File("screen.png");
        ImageIO.write(capture, "png", imageFile);
    }
}