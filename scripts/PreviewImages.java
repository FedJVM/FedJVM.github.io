// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.LinearGradientPaint;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class PreviewImages {
    private static final int WIDTH = 1200;
    private static final int HEIGHT = 630;
    private static final int MARGIN = 72;
    private static final float JPEG_QUALITY = 0.88f;
    private static final int MAX_TITLE_LINES = 3;
    private static final int MAX_DESCRIPTION_LINES = 2;
    private static final int DESCRIPTION_LINE_HEIGHT = 40;
    private static final int DESCRIPTION_LAST_BASELINE = HEIGHT - 92;
    private static final int TITLE_WIDTH = 1000;
    private static final int[] TITLE_FONT_SIZES = {68, 60, 54, 48};
    private static final String FIELD_SEPARATOR = "\t";
    private static final int FIELD_COUNT = 5;

    private static final Color NAVY = new Color(0x12304f);
    private static final Color NAVY_DEEP = new Color(0x08192b);
    private static final Color ORANGE = new Color(0xe76f00);
    private static final Color EMBER = new Color(0xf89820);
    private static final Color BLUE = new Color(0x5382a1);
    private static final Color CUP_SHADOW = new Color(0x2f5f86);
    private static final Color PALE = new Color(0xd6e2ee);
    private static final Color MUTED = new Color(0x9fb6cc);
    private static final Color KICKER = new Color(0xffd9b3);

    private static final String SANS_FAMILY = firstInstalled("Helvetica Neue", "Helvetica", "Arial", Font.SANS_SERIF);
    private static final String MONO_FAMILY = firstInstalled("Menlo", "SF Mono", "DejaVu Sans Mono", Font.MONOSPACED);

    record PreviewCard(Path target, String kicker, String title, String description, String address) {}

    public static void main(String[] arguments) throws IOException {
        if (arguments.length != 1) {
            throw new IllegalArgumentException("usage: java scripts/PreviewImages.java <cards.tsv>");
        }
        List<PreviewCard> cards = readCards(Path.of(arguments[0]));
        for (PreviewCard card : cards) {
            Files.createDirectories(card.target().getParent());
            writeJpeg(drawCard(card), card.target());
        }
        System.out.println("drew " + cards.size() + " preview images");
    }

    private static List<PreviewCard> readCards(Path manifest) throws IOException {
        List<PreviewCard> cards = new ArrayList<>();
        for (String line : Files.readAllLines(manifest)) {
            if (line.isBlank()) {
                continue;
            }
            String[] fields = line.split(FIELD_SEPARATOR, -1);
            if (fields.length != FIELD_COUNT) {
                throw new IllegalArgumentException("expected " + FIELD_COUNT + " tab-separated fields: " + line);
            }
            cards.add(new PreviewCard(Path.of(fields[0]), fields[1], fields[2], fields[3], fields[4]));
        }
        return cards;
    }

    private static BufferedImage drawCard(PreviewCard card) {
        BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        graphics.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        paintBackground(graphics);
        paintBrand(graphics);
        int titleBottom = paintTitle(graphics, card.kicker(), card.title());
        paintDescription(graphics, card.description(), titleBottom);
        paintAddress(graphics, card.address());
        graphics.dispose();
        return image;
    }

    private static void paintBackground(Graphics2D graphics) {
        graphics.setPaint(new GradientPaint(0, 0, NAVY, WIDTH, HEIGHT, NAVY_DEEP));
        graphics.fillRect(0, 0, WIDTH, HEIGHT);
        graphics.setPaint(new RadialGradientPaint(1080, 60, 560, new float[] {0f, 1f},
            new Color[] {new Color(83, 130, 161, 120), new Color(83, 130, 161, 0)}));
        graphics.fillRect(0, 0, WIDTH, HEIGHT);
        graphics.setPaint(new RadialGradientPaint(80, 660, 460, new float[] {0f, 1f},
            new Color[] {new Color(231, 111, 0, 70), new Color(231, 111, 0, 0)}));
        graphics.fillRect(0, 0, WIDTH, HEIGHT);
        graphics.setPaint(new LinearGradientPaint(0, 0, WIDTH, 0, new float[] {0f, 0.45f, 1f}, new Color[] {ORANGE, EMBER, BLUE}));
        graphics.fillRect(0, HEIGHT - 12, WIDTH, 12);
    }

    private static void paintBrand(Graphics2D graphics) {
        drawCup(graphics, MARGIN - 6, 50, 1.05);
        graphics.setFont(new Font(MONO_FAMILY, Font.BOLD, 34));
        graphics.setColor(Color.WHITE);
        int wordStart = MARGIN + 66;
        graphics.drawString("Fed", wordStart, 100);
        graphics.setColor(EMBER);
        graphics.drawString("JVM", wordStart + graphics.getFontMetrics().stringWidth("Fed"), 100);
    }

    private static int paintTitle(Graphics2D graphics, String kicker, String title) {
        graphics.setFont(new Font(MONO_FAMILY, Font.BOLD, 22));
        graphics.setColor(KICKER);
        graphics.drawString(kicker.toUpperCase(), MARGIN, 196);
        Font titleFont = fittingTitleFont(graphics, title);
        graphics.setFont(titleFont);
        graphics.setColor(Color.WHITE);
        FontMetrics metrics = graphics.getFontMetrics();
        int lineHeight = Math.round(titleFont.getSize() * 1.14f);
        int baseline = 196 + 30 + metrics.getAscent();
        for (String line : wrap(metrics, title, TITLE_WIDTH, MAX_TITLE_LINES)) {
            graphics.drawString(line, MARGIN, baseline);
            baseline += lineHeight;
        }
        return baseline - lineHeight + metrics.getDescent();
    }

    private static Font fittingTitleFont(Graphics2D graphics, String title) {
        for (int size : TITLE_FONT_SIZES) {
            Font candidate = new Font(SANS_FAMILY, Font.BOLD, size);
            FontMetrics metrics = graphics.getFontMetrics(candidate);
            if (wrap(metrics, title, TITLE_WIDTH, Integer.MAX_VALUE).size() <= MAX_TITLE_LINES) {
                return candidate;
            }
        }
        return new Font(SANS_FAMILY, Font.BOLD, TITLE_FONT_SIZES[TITLE_FONT_SIZES.length - 1]);
    }

    private static void paintDescription(Graphics2D graphics, String description, int titleBottom) {
        graphics.setFont(new Font(SANS_FAMILY, Font.PLAIN, 28));
        graphics.setColor(PALE);
        FontMetrics metrics = graphics.getFontMetrics();
        int baseline = titleBottom + 30 + metrics.getAscent();
        int linesThatFit = (DESCRIPTION_LAST_BASELINE - baseline) / DESCRIPTION_LINE_HEIGHT + 1;
        int lineCount = Math.min(MAX_DESCRIPTION_LINES, linesThatFit);
        if (lineCount < 1) {
            return;
        }
        for (String line : wrap(metrics, description, TITLE_WIDTH, lineCount)) {
            graphics.drawString(line, MARGIN, baseline);
            baseline += DESCRIPTION_LINE_HEIGHT;
        }
    }

    private static void paintAddress(Graphics2D graphics, String address) {
        graphics.setFont(new Font(MONO_FAMILY, Font.PLAIN, 22));
        graphics.setColor(MUTED);
        graphics.drawString(address, MARGIN, HEIGHT - 44);
    }

    private static List<String> wrap(FontMetrics metrics, String text, int maximumWidth, int maximumLines) {
        List<String> lines = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        for (String word : text.split("\\s+")) {
            String candidate = current.isEmpty() ? word : current + " " + word;
            if (metrics.stringWidth(candidate) <= maximumWidth || current.isEmpty()) {
                current = new StringBuilder(candidate);
                continue;
            }
            lines.add(current.toString());
            current = new StringBuilder(word);
        }
        if (!current.isEmpty()) {
            lines.add(current.toString());
        }
        if (lines.size() <= maximumLines) {
            return lines;
        }
        List<String> kept = new ArrayList<>(lines.subList(0, maximumLines));
        kept.set(maximumLines - 1, ellipsize(metrics, kept.get(maximumLines - 1), maximumWidth));
        return kept;
    }

    private static String ellipsize(FontMetrics metrics, String line, int maximumWidth) {
        String shortened = line;
        while (!shortened.isEmpty() && metrics.stringWidth(shortened + "…") > maximumWidth) {
            shortened = shortened.substring(0, shortened.lastIndexOf(' ') > 0 ? shortened.lastIndexOf(' ') : shortened.length() - 1);
        }
        return shortened.replaceAll("[\\s,;:.]+$", "") + "…";
    }

    private static void drawCup(Graphics2D graphics, double x, double y, double scale) {
        AffineTransform saved = graphics.getTransform();
        graphics.translate(x, y);
        graphics.scale(scale, scale);
        graphics.setColor(CUP_SHADOW);
        graphics.fill(new Ellipse2D.Double(9, 53.4, 42, 7.2));
        graphics.setColor(BLUE);
        graphics.fill(new RoundRectangle2D.Double(13, 29, 33, 25, 14, 14));
        graphics.fill(new Rectangle2D.Double(13, 29, 33, 10));
        graphics.setStroke(new BasicStroke(4, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        graphics.draw(new Arc2D.Double(41.5, 33, 13, 13, 90, -180, Arc2D.OPEN));
        graphics.setColor(EMBER);
        graphics.setStroke(new BasicStroke(3.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        Path2D steam = new Path2D.Double();
        steam.moveTo(24, 24);
        steam.curveTo(20, 18, 28, 14, 24, 7);
        steam.moveTo(34, 24);
        steam.curveTo(30, 18, 38, 14, 34, 7);
        graphics.draw(steam);
        graphics.setTransform(saved);
    }

    private static void writeJpeg(BufferedImage image, Path target) throws IOException {
        ImageWriter writer = ImageIO.getImageWritersByFormatName("jpeg").next();
        ImageWriteParam parameters = writer.getDefaultWriteParam();
        parameters.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
        parameters.setCompressionQuality(JPEG_QUALITY);
        Files.deleteIfExists(target);
        try (ImageOutputStream output = ImageIO.createImageOutputStream(target.toFile())) {
            writer.setOutput(output);
            writer.write(null, new IIOImage(image, null, null), parameters);
        } finally {
            writer.dispose();
        }
    }

    private static String firstInstalled(String... families) {
        Set<String> installed = Set.of(GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames());
        for (String family : families) {
            if (installed.contains(family)) {
                return family;
            }
        }
        return families[families.length - 1];
    }
}
