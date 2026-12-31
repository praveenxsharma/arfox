# This Source Code Form is subject to the terms of the Mozilla Public
# License, v. 2.0. If a copy of the MPL was not distributed with this
# file, You can obtain one at http://mozilla.org/MPL/2.0/.

"""Focused host checks for the static launch treatment; no device required."""

from pathlib import Path
import re
import unittest
import xml.etree.ElementTree as ET

RES = Path(__file__).resolve().parents[2] / "mobile/android/fenix/app/src/main/res"
ANDROID = "{http://schemas.android.com/apk/res/android}"


def parse_resource(path):
    return ET.parse(RES / path).getroot()


def luminance(hex_color):
    # Android's 8-digit color syntax is AARRGGBB.
    if len(hex_color) != 9 or not hex_color.startswith("#FF"):
        raise ValueError("Expected an opaque #FFRRGGBB resource")
    srgb = [int(hex_color[offset:offset + 2], 16) / 255 for offset in (3, 5, 7)]
    linear = [c / 12.92 if c <= 0.04045 else ((c + 0.055) / 1.055) ** 2.4 for c in srgb]
    return sum(c * weight for c, weight in zip(linear, (0.2126, 0.7152, 0.0722)))


class SplashResourcesTest(unittest.TestCase):
    def test_static_icon_preserves_native_startup_theme(self):
        theme = parse_resource("values/styles.xml").find("./style[@name='SplashScreenThemeBase']")
        self.assertEqual(theme.get("parent"), "Theme.SplashScreen")
        items = {item.get("name"): item.text for item in theme.findall("item")}
        self.assertEqual(items["windowSplashScreenAnimatedIcon"], "@drawable/ic_splash_logo")
        self.assertEqual(items["windowSplashScreenBackground"], "@color/fx_mobile_splashscreen_background")
        self.assertEqual(items["postSplashScreenTheme"], "@style/NormalTheme")
        self.assertNotIn("windowSplashScreenAnimationDuration", items)
        self.assertNotIn("android:windowSplashScreenAnimationDuration", items)
        self.assertNotIn("windowSplashScreenIconBackgroundColor", items)

    def test_static_arfox_splash_emblem(self):
        vector = parse_resource("drawable/ic_splash_logo.xml")
        self.assertEqual(vector.tag, "vector")
        for attr in ("width", "height"):
            self.assertEqual(vector.get(ANDROID + attr), "288dp")
        for attr in ("viewportWidth", "viewportHeight"):
            self.assertEqual(vector.get(ANDROID + attr), "288")
        paths = vector.findall("path")
        self.assertGreaterEqual(len(paths), 5)
        self.assertEqual([child.tag for child in vector], ["path"] * len(paths))
        # Outer medallion circle stays centered at (144, 144) within the 288x288 viewport.
        self.assertIn("M48,144 A96,96", paths[0].get(ANDROID + "pathData"))
        for path in paths:
            self.assertTrue(path.get(ANDROID + "pathData"))

    def test_light_and_dark_ink_contrast(self):
        for qualifier in ("values", "values-night"):
            with self.subTest(qualifier=qualifier):
                colors = {
                    entry.get("name"): entry.text.strip()
                    for entry in parse_resource(f"{qualifier}/colors.xml").findall("color")
                    if entry.text
                }
                fg = luminance(colors["fx_mobile_on_surface"])
                bg = luminance(colors["fx_mobile_splashscreen_background"])
                self.assertGreaterEqual((max(fg, bg) + 0.05) / (min(fg, bg) + 0.05), 4.5)


if __name__ == "__main__":
    unittest.main()
