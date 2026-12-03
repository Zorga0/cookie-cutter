package com.cookiecutter;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.Stroke;
import java.awt.geom.Area;
import java.util.ArrayList;
import java.util.List;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.Point;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.OverlayPriority;

/**
 * Draw dims the screen + outlines profile cutouts,
 * Coordinates = canvas.
 */
public class CookieCutterOverlay extends Overlay
{
    private static final Color DIM = new Color(0, 0, 0, 90);
    private static final Color FILL = new Color(0, 150, 255, 60);
    private static final Color BORDER = new Color(0, 150, 255, 230);
    private static final Color OUTLINE = new Color(255, 255, 255, 200);
    private static final Stroke DASHED = new BasicStroke(
            1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[]{6f, 4f}, 0f);

    private static final int OFFSET_X = 14;
    private static final int OFFSET_Y = 28;

    private final Client client;

    private volatile boolean active;
    private volatile String hint = "";
    private volatile Rectangle selection;
    private volatile List<Rectangle> outlines = new ArrayList<>();

    @Inject
    public CookieCutterOverlay(Client client)
    {
        this.client = client;
        setPosition(OverlayPosition.DYNAMIC);
        setLayer(OverlayLayer.ALWAYS_ON_TOP);
        setPriority(OverlayPriority.HIGHEST);
    }

    void start(String hint, List<Rectangle> outlines)
    {
        this.hint = hint;
        this.outlines = new ArrayList<>(outlines);
        this.selection = null;
        this.active = true;
    }

    void setHint(String hint)
    {
        this.hint = hint;
    }

    void setOutlines(List<Rectangle> outlines)
    {
        this.outlines = new ArrayList<>(outlines);
    }

    void setSelection(Rectangle selection)
    {
        this.selection = selection;
    }

    void clear()
    {
        this.active = false;
        this.selection = null;
        this.outlines = new ArrayList<>();
    }

    @Override
    public Dimension render(Graphics2D g)
    {
        if (!active)
        {
            return null;
        }

        int canvasW = client.getCanvasWidth();
        int canvasH = client.getCanvasHeight();
        Rectangle sel = selection;
        List<Rectangle> existing = outlines;

        Area dim = new Area(new Rectangle(0, 0, canvasW, canvasH));
        if (sel != null)
        {
            dim.subtract(new Area(sel));
        }
        g.setColor(DIM);
        g.fill(dim);

        Stroke previous = g.getStroke();
        g.setStroke(DASHED);
        g.setColor(OUTLINE);
        for (Rectangle r : existing)
        {
            g.drawRect(r.x, r.y, r.width, r.height);
        }
        g.setStroke(previous);

        if (sel != null)
        {
            g.setColor(FILL);
            g.fillRect(sel.x, sel.y, sel.width, sel.height);
            g.setColor(BORDER);
            g.drawRect(sel.x, sel.y, sel.width, sel.height);
        }

        Point mouse = client.getMouseCanvasPosition();
        if (mouse != null && mouse.getX() >= 0 && mouse.getY() >= 0)
        {
            FontMetrics fm = g.getFontMetrics();
            int textWidth = fm.stringWidth(hint);

            int x = mouse.getX() + OFFSET_X;
            int y = mouse.getY() + OFFSET_Y;

            if (x + textWidth > canvasW)
            {
                x = mouse.getX() - OFFSET_X - textWidth;
            }
            if (y > canvasH - 4)
            {
                y = mouse.getY() - OFFSET_X;
            }

            g.setColor(Color.BLACK);
            g.drawString(hint, x + 1, y + 1);
            g.setColor(Color.WHITE);
            g.drawString(hint, x, y);
        }

        return null;
    }
}