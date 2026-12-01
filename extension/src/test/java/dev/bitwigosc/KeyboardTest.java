package dev.bitwigosc;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.OptionalInt;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import dev.bitwigosc.KeyboardCommand.Shift;

class KeyboardTest
{
   private final Keyboard keyboard = new Keyboard();

   @Test
   void startsAtC3ToC5LikeBitwigNamesThem()
   {
      // Bitwig は MIDI の 60 を C3 と呼ぶ。鍵盤は 25 鍵(2 オクターブと上の C)。
      assertEquals("C3–C5", keyboard.rangeLabel());
      assertEquals(OptionalInt.of(60), keyboard.press(0));
      assertEquals(OptionalInt.of(84), keyboard.press(Keyboard.KEY_COUNT - 1));
   }

   @Test
   void releasingStopsThePitchThatWasStarted()
   {
      keyboard.press(4);

      assertEquals(OptionalInt.of(64), keyboard.release(4));
   }

   @Test
   void releasingAfterAnOctaveShiftStopsTheOldPitch()
   {
      // 押したまま ▶ を押しても、離したときは鳴らした音を止める(止め忘れて鳴り続けないように)。
      keyboard.press(0);
      keyboard.shift(Shift.UP);

      assertEquals(OptionalInt.of(60), keyboard.release(0));
      assertEquals(OptionalInt.of(72), keyboard.press(0));
   }

   @Test
   void ignoresASecondPressAndAReleaseWithoutPress()
   {
      keyboard.press(2);

      assertTrue(keyboard.press(2).isEmpty());
      assertTrue(keyboard.release(3).isEmpty());
      assertEquals(OptionalInt.of(62), keyboard.release(2));
      assertTrue(keyboard.release(2).isEmpty());
   }

   @Test
   void releasesEveryHeldKeyAtOnce()
   {
      keyboard.press(0);
      keyboard.shift(Shift.UP);
      keyboard.press(4);

      assertTrue(keyboard.isHolding());
      assertArrayEquals(new int[] { 60, 76 }, keyboard.releaseAll());
      assertFalse(keyboard.isHolding());
      assertArrayEquals(new int[0], keyboard.releaseAll());
      assertTrue(keyboard.release(0).isEmpty());
   }

   @Test
   void shiftsByOneOctave()
   {
      assertTrue(keyboard.shift(Shift.UP));
      assertEquals("C4–C6", keyboard.rangeLabel());
      assertTrue(keyboard.shift(Shift.DOWN));
      assertTrue(keyboard.shift(Shift.DOWN));
      assertEquals("C2–C4", keyboard.rangeLabel());
   }

   @Test
   void stopsAtTheLowestOctave()
   {
      for (int i = 0; i < 5; i++)
         assertTrue(keyboard.shift(Shift.DOWN));

      assertFalse(keyboard.shift(Shift.DOWN));
      assertEquals("C-2–C0", keyboard.rangeLabel());
      assertEquals(OptionalInt.of(0), keyboard.press(0));
   }

   @Test
   void stopsWhereTheTopKeyIsStillAMidiNote()
   {
      // いちばん上の C は 120(C8)まで。もう 1 つ上げると 132 で、MIDI(0〜127)の外になる。
      for (int i = 0; i < 3; i++)
         assertTrue(keyboard.shift(Shift.UP));

      assertFalse(keyboard.shift(Shift.UP));
      assertEquals("C6–C8", keyboard.rangeLabel());
      assertEquals(OptionalInt.of(120), keyboard.press(Keyboard.KEY_COUNT - 1));
   }

   @ParameterizedTest
   @ValueSource(ints = { -1, Keyboard.KEY_COUNT })
   void rejectsKeysOutsideTheKeyboard(final int key)
   {
      // 届いたアドレスは KeyboardCommand.parse で範囲を確かめてあるので、ここに来たら作りの誤り。
      assertThrows(IllegalArgumentException.class, () -> keyboard.press(key));
      assertThrows(IllegalArgumentException.class, () -> keyboard.release(key));
   }
}
