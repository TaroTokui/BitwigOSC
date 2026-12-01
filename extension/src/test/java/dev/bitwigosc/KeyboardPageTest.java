package dev.bitwigosc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import dev.bitwigosc.MixerLayout.Control;
import dev.bitwigosc.MixerLayout.Frame;
import dev.bitwigosc.MixerLayout.Kind;

class KeyboardPageTest
{
   private static final int KEYS = KeyboardCommand.KEY_COUNT;
   /** 1 オクターブの中で黒鍵になる位置(C を 0 として)。 */
   private static final Set<Integer> BLACK = Set.of(1, 3, 6, 8, 10);

   private final List<Control> controls = KeyboardPage.controls();
   private final Map<String, Control> byName = controls.stream()
      .collect(Collectors.toMap(Control::name, Function.identity()));

   @Test
   void isTheThirdPageOfTheLayout()
   {
      final MixerLayout.Page page = MixerLayout.layout().pages().get(2);

      assertEquals("3", page.name());
      assertEquals("Keyboard", page.tabLabel());
      assertEquals(controls, page.controls());
   }

   @Test
   void sendsEveryKeyAndTheOctaveButtons()
   {
      final Set<String> expected = new HashSet<>(Set.of("/keyboard/octaveDown", "/keyboard/octaveUp"));
      for (int n = 1; n <= KEYS; n++)
         expected.add("/keyboard/" + n + "/note");

      final List<String> sent = controls.stream().map(Control::address).flatMap(Optional::stream).toList();

      assertEquals(expected, Set.copyOf(sent));
      assertEquals(expected.size(), sent.size());
   }

   @Test
   void laysOutTwoOctavesLikeAPiano()
   {
      // 白鍵 15 本を x = 20 から 40 ずつ(隙間 2)。黒鍵は白鍵の境目にまたがり、短い。
      assertEquals(new Frame(20, 40, 38, 356), byName.get("key1").frame());   // C
      assertEquals(new Frame(47, 40, 24, 220), byName.get("key2").frame());   // C#
      assertEquals(new Frame(60, 40, 38, 356), byName.get("key3").frame());   // D
      assertEquals(new Frame(140, 40, 38, 356), byName.get("key6").frame());  // F
      assertEquals(new Frame(167, 40, 24, 220), byName.get("key7").frame());  // F#
      assertEquals(new Frame(580, 40, 38, 356), byName.get("key25").frame()); // 上の C

      long white = 0;
      for (int n = 1; n <= KEYS; n++)
      {
         final boolean black = BLACK.contains((n - 1) % 12);
         final Control key = byName.get("key" + n);
         assertEquals(Kind.KEY, key.kind());
         assertEquals(black ? 220 : 356, key.frame().h(), key.name());
         white += black ? 0 : 1;
      }
      assertEquals(15, white);
   }

   @Test
   void putsAWhiteOrBlackBoxUnderEveryKey()
   {
      // 鍵は枠のないボタンなので、離しているときは下の箱の色が鍵の色になる。押すと橙で塗られる。
      for (int n = 1; n <= KEYS; n++)
      {
         final Control key = byName.get("key" + n);
         final Control box = byName.get("keyColor" + n);
         final boolean black = BLACK.contains((n - 1) % 12);
         assertEquals(Kind.BOX, box.kind());
         assertEquals(key.frame(), box.frame());
         assertEquals(black ? KeyboardPage.BLACK_KEY : KeyboardPage.WHITE_KEY, box.color());
         assertEquals(MixerLayout.ORANGE, key.color());
         assertTrue(controls.indexOf(box) < controls.indexOf(key), key.name());
      }
   }

   @Test
   void drawsTheBlackKeysAboveTheWhiteKeys()
   {
      // TouchOSC は後ろの部品ほど上に描き、触れたときも上の部品が受ける。黒鍵を白鍵より後ろに置く。
      int lastWhite = -1;
      int firstBlack = Integer.MAX_VALUE;
      for (int i = 0; i < controls.size(); i++)
      {
         final Control c = controls.get(i);
         if (c.kind() != Kind.KEY && c.kind() != Kind.BOX)
            continue;
         if (c.frame().h() == 356)
            lastWhite = i;
         else
            firstBlack = Math.min(firstBlack, i);
      }
      assertTrue(lastWhite < firstBlack);
   }

   @Test
   void putsTheOctaveButtonsAndTheRangeAboveTheKeys()
   {
      // ◀ はページ 1・2 の ▲ と同じ所。
      assertEquals(MixerLayout.SCROLL_UP_FRAME, byName.get("octaveDown").frame());
      assertEquals("◀", byName.get("octaveDownLabel").text());
      assertEquals(new Frame(200, 0, 50, 36), byName.get("octaveUp").frame());
      assertEquals("▶", byName.get("octaveUpLabel").text());
      assertEquals(Kind.MOMENTARY_BUTTON, byName.get("octaveUp").kind());

      final Control range = byName.get("keyboardRange");
      assertEquals(Kind.TEXT_LABEL, range.kind());
      assertEquals(new Frame(80, 0, 110, 36), range.frame());
      assertEquals(KeyboardCommand.RANGE_ADDRESS, "/" + range.tag() + "/" + range.oscName());
      assertEquals(new Keyboard().rangeLabel(), range.text());
   }

   @Test
   void keepsEveryControlOnThePage()
   {
      for (final Control c : controls)
         assertTrue(MixerLayoutTest.fits(c.frame(), MixerLayout.PAGE_FRAME), c.name());
   }
}
