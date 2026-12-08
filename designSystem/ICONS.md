# Icons

The vector drawables of `src/commonMain/composeResources/drawable/ic_*.xml`, in this module and in
`shared`, are from [Tabler Icons](https://tabler.io/icons) (outline), by Paweł Kuna, under the
[MIT License](https://github.com/tabler/tabler-icons/blob/main/LICENSE):

```
MIT License

Copyright (c) 2020-2026 Paweł Kuna

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
```

The About screen of the app credits them.

Taken as SVG (24 × 24, a stroke of 2) from the `tabler` set of
[Iconify](https://icon-sets.iconify.design/tabler/), `<name>` (the outline style), and written as
Android vector drawables: each shape becomes a `path` (a `circle` or a `rect` rewritten as a path,
the attributes of a `g` given to its shapes), a stroke (`currentColor`) keeps its width, caps and
joins (`android:strokeWidth`, `android:strokeLineCap`, `android:strokeLineJoin`) with
`android:strokeColor="#FFFFFFFF"`, and a fill becomes `android:fillColor="#FFFFFFFF"`. The color
comes from the component that draws the icon. An arrow that points along the reading direction keeps
`android:autoMirrored="true"`.

`ic_google` is the logo of Google, for its sign-in button.
