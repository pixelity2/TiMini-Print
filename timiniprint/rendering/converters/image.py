from __future__ import annotations

from .base import ImageLoader, ListPageSource, Page, PageSource, RasterConverter


class ImageConverter(RasterConverter):
    def __init__(
        self,
        *,
        image_loader: ImageLoader | None = None,
        trim_side_margins: bool = True,
        trim_top_bottom_margins: bool = True,
        rotate_90_clockwise: bool = False,
        rotation_degrees: int = 0,
        optimize_size: bool = False,
    ) -> None:
        if rotate_90_clockwise and rotation_degrees == 0:
            rotation_degrees = 90
        super().__init__(
            trim_side_margins=trim_side_margins,
            trim_top_bottom_margins=trim_top_bottom_margins,
            rotation_degrees=rotation_degrees,
        )
        self._image_loader = image_loader or self.load_image
        self._rotate_90_clockwise = rotate_90_clockwise or (rotation_degrees == 90)
        self._optimize_size = optimize_size

    def open(self, path: str, width: int) -> PageSource:
        img = self._image_loader(path)
        img = self._normalize_image(img)
        img = self._maybe_trim_margins(img)
        if self._optimize_size:
            if img.width > img.height:
                img = self._rotate_image_90(img)
            elif self._rotate_90_clockwise:
                img = self._rotate_image(img)
        else:
            img = self._rotate_image(img)
        img = self._resize_to_width(img, width)
        return ListPageSource([Page(img, dither=True, is_text=False)])
