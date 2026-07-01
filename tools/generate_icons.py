from PIL import Image
import os

SRC = r"C:\Users\Asus\.cursor\projects\d-Protfolio\assets\c__Users_Asus_AppData_Roaming_Cursor_User_workspaceStorage_empty-window_images_image-cf6ea47d-0912-4567-aa45-542bf49ee53b.png"
BASE = r"C:\Users\Asus\Downloads\Lg fitness\app\src\main\res"

logo = Image.open(SRC).convert("RGBA")

drawable_dir = os.path.join(BASE, "drawable")
os.makedirs(drawable_dir, exist_ok=True)
logo.save(os.path.join(drawable_dir, "ic_app_logo.png"), optimize=True)

FG_SIZES = {
    "mipmap-mdpi": 108,
    "mipmap-hdpi": 162,
    "mipmap-xhdpi": 216,
    "mipmap-xxhdpi": 324,
    "mipmap-xxxhdpi": 432,
}

LAUNCHER_SIZES = {
    "mipmap-mdpi": 48,
    "mipmap-hdpi": 72,
    "mipmap-xhdpi": 96,
    "mipmap-xxhdpi": 144,
    "mipmap-xxxhdpi": 192,
}


def fit_logo(canvas_size, scale=0.72):
    fg = Image.new("RGBA", (canvas_size, canvas_size), (0, 0, 0, 0))
    target = int(canvas_size * scale)
    ratio = min(target / logo.width, target / logo.height)
    new_size = (max(1, int(logo.width * ratio)), max(1, int(logo.height * ratio)))
    resized = logo.resize(new_size, Image.Resampling.LANCZOS)
    x = (canvas_size - new_size[0]) // 2
    y = (canvas_size - new_size[1]) // 2
    fg.paste(resized, (x, y), resized)
    return fg


def solid_bg(size, color=(0, 0, 0, 255)):
    return Image.new("RGBA", (size, size), color)


for folder, size in FG_SIZES.items():
    out_dir = os.path.join(BASE, folder)
    os.makedirs(out_dir, exist_ok=True)
    fg = fit_logo(size)
    bg = solid_bg(size)
    fg.save(os.path.join(out_dir, "ic_launcher_foreground.webp"), "WEBP", quality=95)
    bg.convert("RGB").save(os.path.join(out_dir, "ic_launcher_background.webp"), "WEBP", quality=95)

    launcher_size = LAUNCHER_SIZES[folder]
    fg_small = fit_logo(launcher_size)
    bg_small = solid_bg(launcher_size)
    composed = Image.alpha_composite(bg_small, fg_small)
    composed.save(os.path.join(out_dir, "ic_launcher.webp"), "WEBP", quality=95)
    composed.save(os.path.join(out_dir, "ic_launcher_round.webp"), "WEBP", quality=95)

print("Generated launcher assets successfully")
