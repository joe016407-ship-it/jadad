package dev.nebula.visuals.config;

import java.util.List;
import static dev.nebula.visuals.config.Setting.*;

/** The whole module registry. Settings are public fields so hot paths read them without map lookups. */
public final class Modules {
    private Modules() {}

    // Visuals
    public static final Setting overlayMaxMb = number("maxMb", "Max file size (MB)", 25, 1, 200, 1);
    public static final Setting overlayMaxDim = number("maxDim", "Max decoded size (px)", 512, 64, 2048, 64);
    public static final Setting overlayMaxFrames = number("maxFrames", "Max GIF/video frames", 200, 1, 600, 1);
    public static final Module overlays = new Module("overlays", Category.VISUALS, "Overlays",
            "PNG, JPG, GIF and video layers on the HUD (F12 edits)", true, overlayMaxMb, overlayMaxDim, overlayMaxFrames);

    public static final Setting skyStyle = choice("style", "Style", "nebula", "gradient", "nebula", "aurora", "voronoi", "storm", "galaxy", "caustic", "billow");
    public static final Setting skyTop = color("top", "Zenith colour", 0xFF0B0620);
    public static final Setting skyHorizon = color("horizon", "Horizon colour", 0xFF2A1458);
    public static final Setting skyGlow = color("glow", "Effect colour", 0xFF9B6BFF);
    public static final Setting starDensity = number("stars", "Star count", 900, 0, 3000, 50);
    public static final Setting starTwinkle = number("twinkle", "Twinkle", 0.5, 0, 1, 0.05);
    public static final Setting skySpeed = number("speed", "Animation speed", 1, 0, 4, 0.1);
    public static final Setting nebulaFile = text("image", "Nebula image (file)", "");
    public static final Setting nebulaOpacity = number("imageOpacity", "Image opacity", 0.6, 0, 1, 0.05);
    public static final Setting skyOverworld = bool("overworld", "Overworld", true);
    public static final Setting skyOther = bool("other", "Other sky dimensions", true);
    public static final Setting skyExcluded = text("excluded", "Excluded dimension ids", "");
    public static final Module sky = new Module("sky", Category.VISUALS, "Custom Sky", "Animated sky with stars", false,
            skyStyle, skyTop, skyHorizon, skyGlow, starDensity, starTwinkle, skySpeed, nebulaFile, nebulaOpacity,
            skyOverworld, skyOther, skyExcluded);

    public static final Setting menuVanillaLink = bool("vanillaLink", "Show 'Vanilla menu' link", true);
    public static final Setting menuUseSky = bool("skyImage", "Use nebula image as background", false);
    public static final Module mainMenu = new Module("main_menu", Category.VISUALS, "Main Menu",
            "Minimal title screen with your skin", true, menuUseSky, menuVanillaLink);

    // Cosmetics
    public static final Setting wingColor = color("color", "Colour", 0xC0E5484D);
    public static final Setting wingScale = number("size", "Size", 1, 0.5, 2, 0.05);
    public static final Module wings = new Module("wings", Category.COSMETICS, "Wings", "Flapping wings on your model", false, wingColor, wingScale);

    public static final Setting ribbonColor = color("color", "Colour", 0xFFFFB02E);
    public static final Setting ribbonCount = number("ribbons", "Ribbons", 3, 1, 5, 1);
    public static final Setting ribbonLength = number("length", "Length (ticks)", 24, 6, 60, 1);
    public static final Setting ribbonWidth = number("width", "Width", 0.08, 0.02, 0.3, 0.01);
    public static final Module ribbons = new Module("ribbons", Category.COSMETICS, "Ribbon Trail",
            "Glowing ribbons that follow you", false, ribbonColor, ribbonCount, ribbonLength, ribbonWidth);

    public static final Setting particleColor = color("color", "Colour", 0xFF9B6BFF);
    public static final Setting particleDensity = number("density", "Particles per tick", 2, 1, 10, 1);
    public static final Module particles = new Module("particles", Category.COSMETICS, "Particle Trail",
            "Dust particles when you move", false, particleColor, particleDensity);

    public static final Setting flameHorns = bool("flameHorns", "Flame horns", true);
    public static final Setting flameColor = color("flame", "Flame colour", 0xFF2A5CFF);
    public static final Setting halo = bool("halo", "Halo", false);
    public static final Setting haloColor = color("haloColor", "Halo colour", 0xFFFFC83D);
    public static final Setting cone = bool("cone", "Cone hat", false);
    public static final Setting coneColor = color("coneColor", "Cone colour", 0xFFE5484D);
    public static final Module hats = new Module("hats", Category.COSMETICS, "Headwear", "Flame horns, halo and cone hat", false,
            flameHorns, flameColor, halo, haloColor, cone, coneColor);

    // HUD
    public static final Module keystrokes = new Module("keystrokes", Category.HUD, "Keystrokes", "WASD, mouse buttons and space", true);
    public static final Module keybinds = new Module("keybinds", Category.HUD, "Keybinds", "Bound keys with pressed highlight", true);
    public static final Module moduleList = new Module("module_list", Category.HUD, "Active Modules", "Enabled modules and counts", true);
    public static final Module armor = new Module("armor", Category.HUD, "Armor Status", "Your armor and durability", true);
    public static final Module cps = new Module("cps", Category.HUD, "CPS Counter", "Your own clicks per second", false);
    public static final Module info = new Module("info", Category.HUD, "Info Bar", "Name, server, FPS, ping and time", true);

    // Render
    public static final Setting fogColor = color("color", "Colour", 0xFF2A1458);
    public static final Setting fogEnd = number("end", "Distance (blocks, only closer)", 192, 32, 1024, 8);
    public static final Module fog = new Module("fog", Category.RENDER, "Custom Fog", "Fog colour and distance", false, fogColor, fogEnd);

    public static final Setting tintStrength = number("strength", "Strength", 0.12, 0, 0.3, 0.01);
    public static final Module tint = new Module("tint", Category.RENDER, "Time Tint", "Colour wash by time of day", false, tintStrength);

    public static final Setting vignetteStrength = number("strength", "Strength", 0.4, 0, 0.8, 0.05);
    public static final Setting vignetteColor = color("color", "Colour", 0xFF000000);
    public static final Module vignette = new Module("vignette", Category.RENDER, "Vignette", "Soft screen edges", false, vignetteStrength, vignetteColor);

    // Larp
    public static final Setting carMode = choice("mode", "Mode", "bounce", "bounce", "ride");
    public static final Setting carPaint = color("paint", "Lower paint", 0xFF101014);
    public static final Setting carUpper = color("upper", "Upper paint", 0xFFB0122E);
    public static final Setting carUnderglow = bool("underglow", "Neon underglow", true);
    public static final Setting carGlow = color("glow", "Neon colour", 0xFF9B4DFF);
    public static final Setting carRainbow = bool("rainbow", "Rainbow neon", false);
    public static final Setting carFlames = bool("flames", "Exhaust flames", true);
    public static final Setting bounceHeight = number("height", "Bounce height", 0.7, 0.1, 2, 0.05);
    public static final Setting bounceRate = number("rate", "Bounces per second", 2, 0.5, 4, 0.1);
    public static final Module car = new Module("car", Category.LARP, "Limo", "Bounce on it or ride it (F5 to see)", false,
            carMode, carPaint, carUpper, carUnderglow, carGlow, carRainbow, carFlames, bounceHeight, bounceRate);

    public static final Setting moneyAmount = number("amount", "Notes", 70, 10, 140, 5);
    public static final Setting moneyColor = color("color", "Colour", 0xFF2FA35B);
    public static final Module money = new Module("money", Category.LARP, "Money Rain", "Notes falling around you", false, moneyAmount, moneyColor);

    public static final Setting chain = bool("chain", "Gold chain", true);
    public static final Setting shades = bool("shades", "Shades", true);
    public static final Setting crown = bool("crown", "Crown", true);
    public static final Module drip = new Module("drip", Category.LARP, "Drip", "Chain, shades and crown", false, chain, shades, crown);

    public static final Setting ringColor = color("color", "Colour", 0xFF35D6FF);
    public static final Module jumpRings = new Module("jump_rings", Category.LARP, "Jump Rings", "A star ring when you jump", false, ringColor);

    public static final Setting sparkColor = color("color", "Colour", 0xFFFF5A36);
    public static final Module hitSparks = new Module("hit_sparks", Category.LARP, "Hit Sparks", "Sparks when you hit something", false, sparkColor);

    public static final Setting fakeName = text("name", "Name you see", "");
    public static final Setting fakeSkin = text("skin", "Skin file (64x64)", "");
    public static final Setting slimArms = bool("slim", "Slim arms", false);
    public static final Module identity = new Module("identity", Category.LARP, "Name and Skin",
            "Changes your own screen only", false, fakeName, fakeSkin, slimArms);

    public static final Setting bannerText = text("text", "Text", "LARP MODE ON");
    public static final Setting bannerColor = color("color", "Glow colour", 0xFF35D6FF);
    public static final Setting bannerRainbow = bool("rainbow", "Rainbow", false);
    public static final Module banner = new Module("banner", Category.LARP, "Glow Banner", "Big glowing caption", false,
            bannerText, bannerColor, bannerRainbow);

    public static final Module speedo = new Module("speedometer", Category.LARP, "Speedometer", "Speed while in the limo", false);

    // Config
    public static final Setting accent = color("accent", "Accent colour", 0xFFE5484D);
    public static final Setting radius = number("radius", "Corner radius", 6, 0, 10, 1);
    public static final Setting animate = bool("animate", "Animations", true);
    public static final Setting openMs = number("openMs", "Open/close (ms)", 170, 0, 500, 10);
    public static final Setting toggleMs = number("toggleMs", "Toggle slide (ms)", 100, 0, 300, 10);
    public static final Setting grid = bool("grid", "HUD editor grid", true);
    public static final Module ui = new Module("interface", Category.CONFIG, "Interface", "Accent, corners and animation", true,
            accent, radius, animate, openMs, toggleMs, grid);

    public static final Setting updateRepo = text("repo", "GitHub repo (owner/name)", "");
    public static final Module updates = new Module("updates", Category.CONFIG, "Update Check",
            "Check GitHub releases on startup", false, updateRepo);

    public static final List<Module> ALL = List.of(overlays, sky, mainMenu, wings, ribbons, particles, hats,
            car, money, drip, jumpRings, hitSparks, identity, banner, speedo,
            keystrokes, keybinds, moduleList, armor, cps, info, fog, tint, vignette, ui, updates);

    /** One press: every showy effect at once. */
    public static void larpMode() {
        for (Module x : new Module[]{sky, wings, ribbons, hats, car, money, drip, jumpRings, hitSparks, banner, vignette}) x.enabled = true;
        // a clean picture for recording: the HUD boxes can be switched back on one by one
        for (Module x : new Module[]{keystrokes, keybinds, moduleList, armor, cps, info, speedo}) x.enabled = false;
        skyStyle.text = "billow";
        skyTop.num = 0xFF12030AL;
        skyHorizon.num = 0xFF5A0F1EL;
        skyGlow.num = 0xFFFF5A5AL;
    }

    public static List<Module> in(Category c) { return ALL.stream().filter(m -> m.category == c).toList(); }
}
