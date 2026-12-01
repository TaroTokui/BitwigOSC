package dev.bitwigosc;

import java.util.Arrays;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * ページ 3(鍵盤)の操作。音符は Bitwig で選んでいるトラックに送る({@link KeyboardPlayer})。
 * 鍵の番号は「鍵盤のいちばん下の C から何番目か」(1 から数える)。何の音になるかはオクターブで変わる({@link Keyboard})。
 * 鍵のボタンはモーメンタリで、押すと 1、離すと 0 を送ってくる。
 *
 * <pre>
 * /keyboard/{鍵}/note     押すと鳴らし、離すと止める
 * /keyboard/octaveDown    音域を 1 オクターブ下げる(押したときだけ)
 * /keyboard/octaveUp      音域を 1 オクターブ上げる(押したときだけ)
 * /keyboard/range         今の音域の文字(C3–C5 など)。送り返すだけ
 * </pre>
 */
sealed interface KeyboardCommand extends OscCommand permits KeyboardCommand.Key, KeyboardCommand.Octave
{
   /** {@code index} は鍵盤の中の位置(0 始まり)。 */
   record Key(int index) implements KeyboardCommand
   {
      @Override
      public String address()
      {
         return "/" + PREFIX + "/" + (index + 1) + "/" + NOTE_NAME;
      }
   }

   record Octave(Shift shift) implements KeyboardCommand
   {
      @Override
      public String address()
      {
         return "/" + PREFIX + "/" + shift.oscName();
      }
   }

   enum Shift
   {
      DOWN("octaveDown"), UP("octaveUp");

      private final String oscName;

      Shift(final String oscName)
      {
         this.oscName = oscName;
      }

      String oscName()
      {
         return oscName;
      }

      static Optional<Shift> fromOscName(final String name)
      {
         return Arrays.stream(values()).filter(s -> s.oscName.equals(name)).findFirst();
      }
   }

   /** 鍵の数。2 オクターブと上の C。 */
   int KEY_COUNT = 25;

   /** レイアウトの tag の頭。鍵の tag を {@code keyboard/3} にすると、TouchOSC は {@code /keyboard/3/note} を送る。 */
   String PREFIX = "keyboard";
   String NOTE_NAME = "note";
   String RANGE_NAME = "range";
   String RANGE_ADDRESS = "/" + PREFIX + "/" + RANGE_NAME;

   // 番号は OscCommand と同じく 4 桁まで(int に直す前に、桁あふれするものを弾く)。
   Pattern KEY = Pattern.compile("^/keyboard/(\\d{1,4})/note$");
   Pattern OCTAVE = Pattern.compile("^/keyboard/([A-Za-z]+)$");

   /** 決まりの外は空を返す。{@link OscCommand#parse} から呼ばれる(null はそちらで弾く)。 */
   static Optional<KeyboardCommand> parse(final String address)
   {
      final Matcher key = KEY.matcher(address);
      if (key.matches())
      {
         final int number = Integer.parseInt(key.group(1));
         return number >= 1 && number <= KEY_COUNT ? Optional.of(new Key(number - 1)) : Optional.empty();
      }
      final Matcher octave = OCTAVE.matcher(address);
      if (octave.matches())
         return Shift.fromOscName(octave.group(1)).map(Octave::new);
      return Optional.empty();
   }
}
