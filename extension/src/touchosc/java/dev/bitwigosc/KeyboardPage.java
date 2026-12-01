package dev.bitwigosc;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import dev.bitwigosc.KeyboardCommand.Shift;
import dev.bitwigosc.MixerLayout.Color;
import dev.bitwigosc.MixerLayout.Control;
import dev.bitwigosc.MixerLayout.Frame;
import dev.bitwigosc.MixerLayout.Kind;

/**
 * ページ 3(鍵盤)の部品。2 オクターブと上の C(25 鍵)と、音域を変える ◀ ▶。
 * 音符は Bitwig で選んでいるトラックで鳴る({@link KeyboardPlayer})。
 *
 * <pre>
 *  x:    20      80        200
 *  y=0  [◀]   [C3–C5]     [▶]      音域を 1 オクターブずつ(◀ はページ 1・2 の ▲ と同じ所)
 *  y=40  ┃█┃█┃┃█┃█┃█┃┃ ...           白鍵 15 本(高さ 356)と黒鍵 10 本(高さ 220)
 * </pre>
 *
 * 鍵は「白か黒の箱の上に、枠のないボタン」を重ねる。離しているときは箱の色が見え、押すと橙で塗られる。
 * TouchOSC は後ろの部品ほど上に描くので、白鍵をすべて置いてから黒鍵を置く(重なる所は黒鍵が受ける)。
 */
final class KeyboardPage
{
   static final Color WHITE_KEY = new Color(0.9, 0.9, 0.9, 1);
   static final Color BLACK_KEY = new Color(0.15, 0.15, 0.15, 1);

   private static final int KEY_COUNT = KeyboardCommand.KEY_COUNT;
   /** 1 オクターブの中で黒鍵になる位置(C を 0 として)。 */
   private static final Set<Integer> BLACK = Set.of(1, 3, 6, 8, 10);

   /** 鍵の段。上の 0〜36 は ◀ ▶ の段(ページ 1・2 の ▲ の段と同じ)。 */
   private static final int KEY_Y = MixerLayout.ROW_Y;
   private static final int KEYS_X = 20;
   /** 白鍵は 40 ずつ並べ、幅 38(隙間 2 で境目が見える)。15 本で x = 618 まで。 */
   private static final int WHITE_STEP = 40;
   private static final int WHITE_WIDTH = 38;
   /** ページの高さ 400 の下に 4 を残す(ページ 1・2 のいちばん下の段と同じ y = 396 で終わる)。 */
   private static final int WHITE_HEIGHT = 356;
   private static final int BLACK_WIDTH = 24;
   private static final int BLACK_HEIGHT = 220;

   private static final int RANGE_X = MixerLayout.COLUMN_X;
   private static final int RANGE_WIDTH = 110;
   private static final Frame OCTAVE_UP_FRAME = new Frame(RANGE_X + RANGE_WIDTH + 10, 0,
      MixerLayout.COLUMN_WIDTH, MixerLayout.ROW_HEIGHT);

   private KeyboardPage()
   {
   }

   static List<Control> controls()
   {
      final List<Control> controls = new ArrayList<>(octaveRow());
      final List<Control> blacks = new ArrayList<>();
      int white = 0;
      for (int key = 0; key < KEY_COUNT; key++)
      {
         if (isBlack(key))
         {
            // 黒鍵は、直前の白鍵と次の白鍵の境目にまたがる。
            final int border = KEYS_X + WHITE_STEP * white;
            blacks.addAll(key(key, new Frame(border - BLACK_WIDTH / 2 - 1, KEY_Y, BLACK_WIDTH, BLACK_HEIGHT),
               BLACK_KEY));
         }
         else
         {
            controls.addAll(key(key, new Frame(KEYS_X + WHITE_STEP * white, KEY_Y, WHITE_WIDTH, WHITE_HEIGHT),
               WHITE_KEY));
            white++;
         }
      }
      controls.addAll(blacks);
      return List.copyOf(controls);
   }

   /** ◀、今の音域の表示、▶。表示の最初の文字は、拡張が動く前の音域(Bitwig から届くと置き換わる)。 */
   private static List<Control> octaveRow()
   {
      final String tag = KeyboardCommand.PREFIX;
      final List<Control> controls = new ArrayList<>();
      controls.addAll(MixerLayout.labeled(Kind.MOMENTARY_BUTTON, Shift.DOWN.oscName(), tag, Shift.DOWN.oscName(),
         MixerLayout.SCROLL_UP_FRAME, MixerLayout.SCROLL, "◀"));
      controls.add(new Control(Kind.TEXT_LABEL, "keyboardRange", tag,
         new Frame(RANGE_X, 0, RANGE_WIDTH, MixerLayout.ROW_HEIGHT), MixerLayout.CLEAR, KeyboardCommand.RANGE_NAME,
         new Keyboard().rangeLabel()));
      controls.addAll(MixerLayout.labeled(Kind.MOMENTARY_BUTTON, Shift.UP.oscName(), tag, Shift.UP.oscName(),
         OCTAVE_UP_FRAME, MixerLayout.SCROLL, "▶"));
      return controls;
   }

   /** 鍵 1 本: 白か黒の箱と、その上の枠のないボタン。tag は {@code keyboard/1} のように鍵の番号まで含む。 */
   private static List<Control> key(final int index, final Frame frame, final Color color)
   {
      final int number = index + 1;
      return List.of(new Control(Kind.BOX, "keyColor" + number, "", frame, color, "", ""),
         new Control(Kind.KEY, "key" + number, KeyboardCommand.PREFIX + "/" + number, frame, MixerLayout.ORANGE,
            KeyboardCommand.NOTE_NAME, ""));
   }

   private static boolean isBlack(final int key)
   {
      return BLACK.contains(key % 12);
   }
}
