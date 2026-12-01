package dev.bitwigosc;

import java.util.Arrays;
import java.util.OptionalInt;

import dev.bitwigosc.KeyboardCommand.Shift;

/**
 * ページ 3 の鍵盤の状態。今の音域(いちばん下の鍵の音)と、押している鍵が鳴らしている音を持つ。
 * Bitwig には触らない(鳴らすのは {@link KeyboardPlayer})ので、単体テストできる。
 * OSC の受信と /sync(拡張のスレッド)の両方から呼ばれるので、メソッドは synchronized にする。
 */
final class Keyboard
{
   static final int KEY_COUNT = KeyboardCommand.KEY_COUNT;

   private static final int OCTAVE = 12;
   /** 最初の音域は C3–C5。Bitwig は MIDI の 60 を C3 と呼ぶ。 */
   private static final int DEFAULT_LOWEST = 60;
   /** いちばん上の鍵が MIDI(0〜127)に収まる、いちばん高い C。上の鍵は 120(C8)。 */
   private static final int HIGHEST_LOWEST = (127 - (KEY_COUNT - 1)) / OCTAVE * OCTAVE;
   /** 押していない鍵の印。 */
   private static final int NONE = -1;

   private int lowest = DEFAULT_LOWEST;
   /** 鍵ごとに、押したときに鳴らした音。音域を変えても、離したときにこの音を止める。 */
   private final int[] playing = new int[KEY_COUNT];

   Keyboard()
   {
      Arrays.fill(playing, NONE);
   }

   /** 鍵 {@code key}(0 始まり)を押した。鳴らす音を返す。押したままの鍵をもう一度押したときは空。 */
   synchronized OptionalInt press(final int key)
   {
      checkKey(key);
      if (playing[key] != NONE)
         return OptionalInt.empty();
      playing[key] = lowest + key;
      return OptionalInt.of(playing[key]);
   }

   /** 鍵 {@code key} を離した。止める音を返す。押していない鍵なら空。 */
   synchronized OptionalInt release(final int key)
   {
      checkKey(key);
      final int pitch = playing[key];
      if (pitch == NONE)
         return OptionalInt.empty();
      playing[key] = NONE;
      return OptionalInt.of(pitch);
   }

   /** 押したままの鍵があるか。 */
   synchronized boolean isHolding()
   {
      return Arrays.stream(playing).anyMatch(pitch -> pitch != NONE);
   }

   /** 押したままの鍵をすべて離した扱いにし、止める音を鍵の順に返す(押していなければ空の配列)。 */
   synchronized int[] releaseAll()
   {
      final int[] pitches = Arrays.stream(playing).filter(pitch -> pitch != NONE).toArray();
      Arrays.fill(playing, NONE);
      return pitches;
   }

   /** 音域を 1 オクターブずらす。端で動けなかったときは false(表示を送り直さなくてよい)。 */
   synchronized boolean shift(final Shift shift)
   {
      final int next = lowest + (shift == Shift.UP ? OCTAVE : -OCTAVE);
      if (next < 0 || next > HIGHEST_LOWEST)
         return false;
      lowest = next;
      return true;
   }

   /** 今の音域。Bitwig と同じ呼び方で、いちばん下といちばん上の C({@code C3–C5} など)。 */
   synchronized String rangeLabel()
   {
      return noteName(lowest) + "–" + noteName(lowest + KEY_COUNT - 1);
   }

   /** C の音の名前。Bitwig は 60 を C3 と呼ぶので、0 は C-2。 */
   private static String noteName(final int c)
   {
      return "C" + (c / OCTAVE - 2);
   }

   private static void checkKey(final int key)
   {
      if (key < 0 || key >= KEY_COUNT)
         throw new IllegalArgumentException("key out of the keyboard: " + key);
   }
}
