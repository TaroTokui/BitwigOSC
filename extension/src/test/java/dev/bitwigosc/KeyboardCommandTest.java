package dev.bitwigosc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import dev.bitwigosc.KeyboardCommand.Key;
import dev.bitwigosc.KeyboardCommand.Octave;
import dev.bitwigosc.KeyboardCommand.Shift;

class KeyboardCommandTest
{
   private static final int TRACKS = 8;
   private static final int SCENES = 8;

   @ParameterizedTest
   @CsvSource({
      "/keyboard/1/note, 0",
      "/keyboard/13/note, 12",
      "/keyboard/25/note, 24",
   })
   void readsKeysAsOneBasedPositionsFromTheLowestKey(final String address, final int index)
   {
      assertEquals(Optional.of(new Key(index)), OscCommand.parse(address, TRACKS, SCENES));
   }

   @Test
   void readsTheOctaveButtons()
   {
      assertEquals(Optional.of(new Octave(Shift.DOWN)), OscCommand.parse("/keyboard/octaveDown", TRACKS, SCENES));
      assertEquals(Optional.of(new Octave(Shift.UP)), OscCommand.parse("/keyboard/octaveUp", TRACKS, SCENES));
   }

   @ParameterizedTest
   @ValueSource(strings = {
      "/keyboard/0/note",     // 1 から数える
      "/keyboard/26/note",    // 鍵盤は 25 鍵
      "/keyboard/99999/note", // 桁あふれする前に弾く
      "/keyboard/1",
      "/keyboard/1/launch",
      "/keyboard/range",      // 送り返す専用
      "/keyboard/octave",
      "/keyboard/octaveUp/1",
      "/keyboard",
   })
   void ignoresKeyboardAddressesOutsideTheProtocol(final String address)
   {
      assertTrue(OscCommand.parse(address, TRACKS, SCENES).isEmpty(), address);
   }

   @Test
   void everyCommandParsesBackFromItsOwnAddress()
   {
      for (int key = 0; key < KeyboardCommand.KEY_COUNT; key++)
      {
         final OscCommand command = new Key(key);
         assertEquals(Optional.of(command), OscCommand.parse(command.address(), TRACKS, SCENES));
      }
      for (final Shift shift : Shift.values())
      {
         final OscCommand command = new Octave(shift);
         assertEquals(Optional.of(command), OscCommand.parse(command.address(), TRACKS, SCENES));
      }
   }

   @Test
   void hasAsManyKeysAsTheKeyboard()
   {
      assertEquals(Keyboard.KEY_COUNT, KeyboardCommand.KEY_COUNT);
   }

   @Test
   void sendsTheRangeBackUnderTheKeyboardPrefix()
   {
      assertEquals("/keyboard/range", KeyboardCommand.RANGE_ADDRESS);
   }
}
