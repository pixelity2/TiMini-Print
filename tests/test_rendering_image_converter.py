from __future__ import annotations

import unittest
from unittest.mock import Mock, patch

from PIL import Image

from timiniprint.rendering.converters.image import ImageConverter


class RenderingImageConverterTests(unittest.TestCase):
    def test_load_pipeline_and_page_flags(self) -> None:
        source = Image.new("RGB", (10, 10))
        load_mock = Mock(return_value=source)
        converter = ImageConverter(image_loader=load_mock)
        with patch.object(
            ImageConverter, "_normalize_image", wraps=ImageConverter._normalize_image
        ) as normalize_mock, patch.object(
            ImageConverter, "_maybe_trim_margins", wraps=converter._maybe_trim_margins
        ) as trim_mock:
            pages = converter.load("dummy.png", 8)
        self.assertEqual(len(pages), 1)
        self.assertTrue(pages[0].dither)
        self.assertFalse(pages[0].is_text)
        self.assertEqual(pages[0].image.width, 8)
        self.assertEqual(load_mock.call_count, 1)
        self.assertEqual(normalize_mock.call_count, 1)
        self.assertEqual(trim_mock.call_count, 1)

    def test_rotate_happens_before_resize_to_print_width(self) -> None:
        source = Image.new("RGB", (800, 200), "black")
        converter = ImageConverter(
            image_loader=Mock(return_value=source),
            rotate_90_clockwise=True,
        )

        pages = converter.load("landscape.png", 384)

        self.assertEqual(pages[0].image.size, (384, 1536))

    def test_optimize_size_auto_rotates_landscape_images(self) -> None:
        # Landscape image: 800 width > 200 height
        source_landscape = Image.new("RGB", (800, 200), "black")
        converter = ImageConverter(
            image_loader=Mock(return_value=source_landscape),
            optimize_size=True,
        )
        pages = converter.load("landscape.png", 384)
        # Rotated to (200, 800), scaled to width 384 -> height 1536
        self.assertEqual(pages[0].image.size, (384, 1536))

    def test_optimize_size_does_not_rotate_portrait_images(self) -> None:
        # Portrait image: 200 width < 800 height
        source_portrait = Image.new("RGB", (200, 800), "black")
        converter = ImageConverter(
            image_loader=Mock(return_value=source_portrait),
            optimize_size=True,
        )
        pages = converter.load("portrait.png", 384)
        # Keeps (200, 800), scaled to width 384 -> height 1536
        self.assertEqual(pages[0].image.size, (384, 1536))


if __name__ == "__main__":
    unittest.main()
