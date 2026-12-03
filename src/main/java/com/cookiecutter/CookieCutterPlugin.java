package com.cookiecutter;

import com.google.inject.Provides;
import java.awt.Component;
import java.awt.IllegalComponentStateException;
import java.awt.MouseInfo;
import java.awt.Point;
import java.awt.PointerInfo;
import java.awt.Rectangle;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.geom.Area;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javax.inject.Inject;
import javax.swing.JOptionPane;
import javax.swing.JRootPane;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import net.runelite.api.Client;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.events.PluginMessage;
import net.runelite.client.input.KeyManager;
import net.runelite.client.input.MouseAdapter;
import net.runelite.client.input.MouseManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.ContainableFrame;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.util.HotkeyListener;

@PluginDescriptor(
		name = "Cookie Cutter",
		description = "Crop the client window to save screen space",
		tags = {"clip", "crop", "cookiecutter", "resize", "window", "always on top"}
)
public class CookieCutterPlugin extends Plugin
{
	private static final int MIN_SIZE = 20;
	private static final int MAX_CUTOUTS = 5;
	private static final int MOVE_INTERVAL_MS = 8;

	// namespace
	private static final String MESSAGE_NAMESPACE = "cookiecutter";

	@Inject
	private Client client;

	@Inject
	private CookieCutterConfig config;

	@Inject
	private ConfigManager configManager;

	@Inject
	private KeyManager keyManager;

	@Inject
	private MouseManager mouseManager;

	@Inject
	private OverlayManager overlayManager;

	@Inject
	private CookieCutterOverlay overlay;

	private ContainableFrame frame;
	private boolean weUndecorated;

	private boolean clipEnabled = false;

	private boolean forcedOnTop;
	private boolean wasOnTop;

	private boolean drawing;
	private Point drawStart;
	private int drawButton;

	private Timer moveTimer;
	private Point moveMouseStart;
	private Point moveFrameStart;

	@Provides
	CookieCutterConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(CookieCutterConfig.class);
	}


	private final HotkeyListener toggleListener = new HotkeyListener(() -> config.toggleHotkey())
	{
		@Override
		public boolean isEnabledOnLoginScreen()
		{
			return true;
		}

		@Override
		public void hotkeyPressed()
		{
			if (drawing)
			{
				cancelDrawing();
				return;
			}
			clipEnabled = !clipEnabled;
			applyShape();
		}
	};

	private final HotkeyListener drawListener = new HotkeyListener(() -> config.drawHotkey())
	{
		@Override
		public boolean isEnabledOnLoginScreen()
		{
			return true;
		}

		@Override
		public void hotkeyPressed()
		{
			if (drawing)
			{
				cancelDrawing();
			}
			else
			{
				startDrawing();
			}
		}
	};

	private final HotkeyListener moveListener = new HotkeyListener(() -> config.moveHotkey())
	{
		@Override
		public boolean isEnabledOnLoginScreen()
		{
			return true;
		}

		@Override
		public void hotkeyPressed()
		{
			startMoving();
		}

		@Override
		public void hotkeyReleased()
		{
			stopMoving();
		}
	};


	private final MouseAdapter drawMouseListener = new MouseAdapter()
	{
		@Override
		public MouseEvent mousePressed(MouseEvent e)
		{
			int button = e.getButton();
			if (!drawing || (button != MouseEvent.BUTTON1 && button != MouseEvent.BUTTON3))
			{
				return e;
			}
			drawStart = e.getPoint();
			drawButton = button;
			overlay.setSelection(new Rectangle(drawStart.x, drawStart.y, 0, 0));
			e.consume();
			return e;
		}

		@Override
		public MouseEvent mouseDragged(MouseEvent e)
		{
			if (!drawing || drawStart == null)
			{
				return e;
			}
			overlay.setSelection(normalise(drawStart, e.getPoint()));
			e.consume();
			return e;
		}

		@Override
		public MouseEvent mouseReleased(MouseEvent e)
		{
			if (!drawing || drawStart == null || e.getButton() != drawButton)
			{
				return e;
			}

			Rectangle result = normalise(drawStart, e.getPoint());
			drawStart = null;

			if (result.width < MIN_SIZE || result.height < MIN_SIZE)
			{
				exitAllModes();
			}
			else if (drawButton == MouseEvent.BUTTON3)
			{
				addCutout(result);
				overlay.setSelection(null);
			}
			else
			{
				finishDrawing(result);
			}

			e.consume();
			return e;
		}
	};

	private final ComponentAdapter resizeListener = new ComponentAdapter()
	{
		@Override
		public void componentResized(ComponentEvent e)
		{
			applyShape();
		}
	};

	private final WindowAdapter focusListener = new WindowAdapter()
	{
		@Override
		public void windowLostFocus(WindowEvent e)
		{
			stopMoving();
		}
	};

	@Override
	protected void startUp()
	{
		frame = findFrame();
		if (frame == null)
		{
			throw new IllegalStateException("Cookie Cutter: could not find the RuneLite window");
		}

		if (!frame.isUndecorated())
		{
			try
			{
				frame.setUndecorated(true);
				frame.getRootPane().setWindowDecorationStyle(JRootPane.FRAME);
				weUndecorated = true;
			}
			catch (IllegalComponentStateException e)
			{
				SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(frame,
						"Please restart RuneLite with Cookie Cutter enabled.\n\n"
								+ "Cookie Cutter needs to remove the window's title bar.\n"
								+ "This can only be done with a restart.",
						"Restart needed", JOptionPane.INFORMATION_MESSAGE));
			}
		}

		frame.addComponentListener(resizeListener);
		frame.addWindowFocusListener(focusListener);

		overlayManager.add(overlay);
		keyManager.registerKeyListener(toggleListener);
		keyManager.registerKeyListener(drawListener);
		keyManager.registerKeyListener(moveListener);
		mouseManager.registerMouseListener(0, drawMouseListener);

		clipEnabled = false;
		drawing = false;
		applyShape();
	}

	@Override
	protected void shutDown()
	{
		stopMoving();

		keyManager.unregisterKeyListener(toggleListener);
		keyManager.unregisterKeyListener(drawListener);
		keyManager.unregisterKeyListener(moveListener);
		mouseManager.unregisterMouseListener(drawMouseListener);
		overlayManager.remove(overlay);
		overlay.clear();

		drawing = false;
		drawStart = null;

		if (frame == null)
		{
			return;
		}

		frame.removeComponentListener(resizeListener);
		frame.removeWindowFocusListener(focusListener);

		updateAlwaysOnTop(false);

		try
		{
			frame.setShape(null);
		}
		catch (IllegalComponentStateException | UnsupportedOperationException ignored)
		{
		}

		if (weUndecorated)
		{
			try
			{
				frame.setUndecorated(false);
				frame.getRootPane().setWindowDecorationStyle(JRootPane.NONE);
				weUndecorated = false;
			}
			catch (IllegalComponentStateException e)
			{
				SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(frame,
						"Restarting RuneLite will bring the title bar back to normal.",
						"Cookie Cutter is turned off", JOptionPane.INFORMATION_MESSAGE));
			}
		}

		frame = null;
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if (CookieCutterConfig.GROUP.equals(event.getGroup()))
		{
			applyShape();
		}
	}

	// Messages from other plugins like Watchdog
	//   namespace: cookiecutter
	//   names:     clip-on, clip-off, clip-toggle, set-profile  (data: {"profile": 1-10})
	@Subscribe
	public void onPluginMessage(PluginMessage event)
	{
		if (!MESSAGE_NAMESPACE.equals(event.getNamespace()))
		{
			return;
		}

		String name = event.getName();
		Map<String, Object> data = event.getData();

		SwingUtilities.invokeLater(() -> handleMessage(name, data));
	}

	private void handleMessage(String name, Map<String, Object> data)
	{
		// ignore while drawing
		if (frame == null || drawing)
		{
			return;
		}

		switch (name)
		{
			case "clip-on":
				clipEnabled = true;
				applyShape();
				break;
			case "clip-off":
				clipEnabled = false;
				applyShape();
				break;
			case "clip-toggle":
				clipEnabled = !clipEnabled;
				applyShape();
				break;
			case "set-profile":
				int number = parseProfileNumber(data);
				CookieCutterConfig.Profile[] profiles = CookieCutterConfig.Profile.values();
				if (number >= 1 && number <= profiles.length)
				{
					// the config change re-applies the shape for us
					configManager.setConfiguration(CookieCutterConfig.GROUP, "activeProfile", profiles[number - 1]);
				}
				break;
			default:
				// unknown message: ignore
				break;
		}
	}

	private static int parseProfileNumber(Map<String, Object> data)
	{
		Object value = data == null ? null : data.get("profile");
		if (value instanceof Number)
		{
			return ((Number) value).intValue();
		}
		if (value instanceof String)
		{
			try
			{
				return Integer.parseInt(((String) value).trim());
			}
			catch (NumberFormatException ignored)
			{
				// fall through
			}
		}
		return -1;
	}

	// Clipping
	private void applyShape()
	{
		if (SwingUtilities.isEventDispatchThread())
		{
			applyShapeNow();
		}
		else
		{
			SwingUtilities.invokeLater(this::applyShapeNow);
		}
	}

	private void applyShapeNow()
	{
		if (frame == null)
		{
			return;
		}

		List<Rectangle> saved = clipEnabled ? getProfileRects(config.activeProfile()) : new ArrayList<>();
		updateAlwaysOnTop(!saved.isEmpty() && config.alwaysOnTopWhenClipped());

		List<Rectangle> rects = drawing ? new ArrayList<>() : saved;

		try
		{
			if (rects.isEmpty())
			{
				frame.setShape(null);
				return;
			}

			Rectangle bounds = new Rectangle(0, 0, frame.getWidth(), frame.getHeight());
			Area area = new Area();
			for (Rectangle r : rects)
			{
				area.add(new Area(r.intersection(bounds)));
			}
			frame.setShape(area.isEmpty() ? null : area);
		}
		catch (IllegalComponentStateException | UnsupportedOperationException ignored)
		{
		}
	}

	private List<Rectangle> getProfileRects(CookieCutterConfig.Profile profile)
	{
		List<Rectangle> rects = new ArrayList<>();
		String raw = configManager.getConfiguration(CookieCutterConfig.GROUP, "profile" + profile.getIndex());
		if (raw == null || raw.trim().isEmpty())
		{
			return rects;
		}

		for (String part : raw.split(";"))
		{
			if (rects.size() >= MAX_CUTOUTS)
			{
				break;
			}

			String[] nums = part.split(",");
			if (nums.length != 4)
			{
				continue;
			}

			try
			{
				int x = Integer.parseInt(nums[0].trim());
				int y = Integer.parseInt(nums[1].trim());
				int w = Integer.parseInt(nums[2].trim());
				int h = Integer.parseInt(nums[3].trim());
				if (w > 0 && h > 0)
				{
					rects.add(new Rectangle(x, y, w, h));
				}
			}
			catch (NumberFormatException ignored)
			{
				// skip
			}
		}
		return rects;
	}

	private void saveProfileRects(CookieCutterConfig.Profile profile, List<Rectangle> rects)
	{
		StringBuilder sb = new StringBuilder();
		for (Rectangle r : rects)
		{
			if (sb.length() > 0)
			{
				sb.append(';');
			}
			sb.append(r.x).append(',').append(r.y).append(',').append(r.width).append(',').append(r.height);
		}
		configManager.setConfiguration(CookieCutterConfig.GROUP, "profile" + profile.getIndex(), sb.toString());
	}

	// Draw
	private void startDrawing()
	{
		drawing = true;
		drawStart = null;
		overlay.start(buildHint(), new ArrayList<>());
		refreshDrawOverlay();
		applyShape();
	}

	private String buildHint()
	{
		return "Cutting...";
	}

	//Dashed outlines
	private void refreshDrawOverlay()
	{
		List<Rectangle> outlines = new ArrayList<>();
		List<Rectangle> saved = getProfileRects(config.activeProfile());
		if (frame != null && client.getCanvas() != null)
		{
			for (Rectangle r : saved)
			{
				Point tl = SwingUtilities.convertPoint(frame, r.getLocation(), client.getCanvas());
				outlines.add(new Rectangle(tl.x, tl.y, r.width, r.height));
			}
		}
		overlay.setOutlines(outlines);
		overlay.setHint(buildHint());
	}

	private void exitAllModes()
	{
		drawing = false;
		drawStart = null;
		clipEnabled = false;
		overlay.clear();
		applyShape();
	}

	private void cancelDrawing()
	{
		drawing = false;
		drawStart = null;
		overlay.clear();
		applyShape();
	}

	private void finishDrawing(Rectangle canvasRect)
	{
		drawing = false;
		drawStart = null;
		overlay.clear();

		if (canvasRect.width < MIN_SIZE || canvasRect.height < MIN_SIZE || frame == null)
		{
			applyShape();
			return;
		}

		List<Rectangle> rects = new ArrayList<>();
		rects.add(toFrameRect(canvasRect));

		clipEnabled = true;
		saveProfileRects(config.activeProfile(), rects);
		applyShape();
	}

	// Add more cutouts
	private void addCutout(Rectangle canvasRect)
	{
		if (frame == null)
		{
			return;
		}

		List<Rectangle> rects = getProfileRects(config.activeProfile());
		if (rects.size() >= MAX_CUTOUTS)
		{
			return;
		}

		rects.add(toFrameRect(canvasRect));
		clipEnabled = true;
		saveProfileRects(config.activeProfile(), rects);
		refreshDrawOverlay();
		applyShape();
	}

	private static Rectangle normalise(Point a, Point b)
	{
		return new Rectangle(
				Math.min(a.x, b.x),
				Math.min(a.y, b.y),
				Math.abs(a.x - b.x),
				Math.abs(a.y - b.y));
	}

	// canvas coordinates > frame coordinates
	private Rectangle toFrameRect(Rectangle canvasRect)
	{
		Point topLeft = SwingUtilities.convertPoint(client.getCanvas(), canvasRect.getLocation(), frame);
		return new Rectangle(topLeft.x, topLeft.y, canvasRect.width, canvasRect.height);
	}

	// Always on top

	private void updateAlwaysOnTop(boolean wantTop)
	{
		if (frame == null)
		{
			return;
		}

		if (wantTop && !forcedOnTop)
		{
			wasOnTop = frame.isAlwaysOnTop();
			frame.setAlwaysOnTop(true);
			forcedOnTop = true;
		}
		else if (!wantTop && forcedOnTop)
		{
			frame.setAlwaysOnTop(wasOnTop);
			forcedOnTop = false;
		}
	}

	// Move window

	private void startMoving()
	{
		if (frame == null || moveTimer != null)
		{
			return;
		}

		PointerInfo info = MouseInfo.getPointerInfo();
		if (info == null)
		{
			return;
		}

		moveMouseStart = info.getLocation();
		moveFrameStart = frame.getLocation();

		moveTimer = new Timer(MOVE_INTERVAL_MS, e ->
		{
			PointerInfo pi = MouseInfo.getPointerInfo();
			if (pi == null || frame == null)
			{
				return;
			}
			Point p = pi.getLocation();
			frame.setLocation(
					moveFrameStart.x + (p.x - moveMouseStart.x),
					moveFrameStart.y + (p.y - moveMouseStart.y));
		});
		moveTimer.start();
	}

	private void stopMoving()
	{
		if (moveTimer != null)
		{
			moveTimer.stop();
			moveTimer = null;
		}
	}

	private ContainableFrame findFrame()
	{
		if (!(client instanceof Component))
		{
			return null;
		}
		return (ContainableFrame) SwingUtilities.getAncestorOfClass(ContainableFrame.class, (Component) client);
	}
}