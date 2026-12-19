# Round 9 - Hebrew-month corner ornaments, Shabbat candles accent, generic radio badges (new chat; attach the approved style sheet + 2 approved holiday ornaments as STYLE reference)

**How to use (owner):** paste the whole block as ONE message. Attach two approved ClockWise ornaments (for example `orn_rosh_hashana` and `orn_purim`) as the style reference. Answer "continue" only if the Stage 1 test image matches them.

```text
REFERENCE: attach two approved ClockWise ornaments. They define the style.

PROJECT: ClockWise, an Android home-screen widget. Beside the holiday ornaments, the widget shows one small painted ornament in its top corner for the current HEBREW MONTH, and a small candle accent on Friday evening. The same app has a music bar that can show a small badge for an internet radio station.

STYLE SYSTEM (identical to every ClockWise asset - do not deviate):
- Soft painted illustration, rounded friendly forms, gentle gradients, NO outlines, NO text, NO letters or numerals.
- One small 4-point sparkle in the upper right, fading by opacity only.
- Subtle contact shadow in dark navy #1B2A3A at 20 %, close to the object only. No glow halos, no pink or purple fringes.
- Warm light from the upper left. Readable at 48 px, calm, not busy. Original work only: no brands, no logos, no copyrighted characters, no photos.

DELIVERABLES (20 images, each 512 x 512 px PNG on a flat exact #FF00FF background that the app keys out; the object centred with 6 % margin; nothing else on the canvas):
Months (the object hints at the month, never a letter):
1. orn_month_tishrei.png - a shofar with a pomegranate.
2. orn_month_cheshvan.png - first rain: a cloud with a few drops over a small green sprout.
3. orn_month_kislev.png - a single candle and a small dreidel-free golden flame (a plain candle).
4. orn_month_tevet.png - a cosy steaming cup on a snowy-blue background shape (no snow text).
5. orn_month_shevat.png - an almond blossom twig.
6. orn_month_adar.png - two small party masks (no faces, abstract).
7. orn_month_nisan.png - a spring flower bouquet with a ribbon.
8. orn_month_iyar.png - a young green wheat sprig with a tiny bird.
9. orn_month_sivan.png - a stalk of golden wheat and a small basket.
10. orn_month_tamuz.png - a bright sun with a slice of watermelon.
11. orn_month_av.png - a quiet candle lantern with a dark-blue evening cloud.
12. orn_month_elul.png - a shofar with a small open book and a ribbon bookmark.
Shabbat:
13. orn_shabbat_candles.png - two lit candles in simple golden holders (warm flame glow only inside the flame).
Generic radio badges (invented shapes, NOT any real station's logo):
14-19. radio_badge_1.png ... radio_badge_6.png - six round badges, each a different simple coloured shape with a small broadcast-wave mark (calm blue, teal, orange, violet, green, rose). No text.
20. radio_badge_default.png - a neutral grey-blue badge with a broadcast-wave mark.

STAGED DELIVERY: Stage 1 = ONLY images 1, 12 and 13 side by side on one white preview sheet with the label of each file name under it (labels only on the preview sheet, not in the files). Wait for me to answer "continue". Stage 2 = the remaining 17 as individual files plus one contact sheet.

VALIDATION REPORT at the end: list every file name, confirm size 512 x 512, background exactly #FF00FF, no outlines, no text, no halos, motion safety (all still images). Say honestly anything you could not meet.
```

After delivery: save the PNGs under `design/ui/originals/round9/`, then ask the coding session to integrate (`scripts/make-art-assets.py ornaments`), wire the month ornament (`Season`-like lookup by Hebrew month) and the radio badge picker.
