package dev.bitwigosc;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import dev.bitwigosc.KeyboardCommand.Key;
import dev.bitwigosc.KeyboardCommand.Octave;
import dev.bitwigosc.KeyboardCommand.Shift;

class KeyboardPlayerTest
{
   private static final double PRESS = 1.0;
   private static final double RELEASE = 0.0;

   /** Bitwig のトラックの代わりに、呼ばれた順に記録する。 */
   private final List<String> notes = new ArrayList<>();
   private final List<String> sent = new ArrayList<>();
   private final KeyboardPlayer player = new KeyboardPlayer(new KeyboardPlayer.Notes()
   {
      @Override
      public void start(final int pitch, final int velocity)
      {
         notes.add("start " + pitch + " " + velocity);
      }

      @Override
      public void stop(final int pitch, final int velocity)
      {
         notes.add("stop " + pitch + " " + velocity);
      }

      @Override
      public void hold(final boolean held)
      {
         notes.add(held ? "pin" : "unpin");
      }
   });
   private final Feedback feedback = new Feedback((address, args) -> sent.add(address + " " + args[0]));

   @Test
   void playsWithVelocity100OnTheTrackPinnedWhileTheKeyIsHeld()
   {
      // 押している間はトラックを固定する。Bitwig で別のトラックを選んでも、止める音は鳴らしたトラックに届く。
      player.apply(new Key(0), PRESS);
      player.apply(new Key(0), RELEASE);

      assertEquals(List.of("pin", "start 60 100", "stop 60 0", "unpin"), notes);
   }

   @Test
   void keepsTheTrackPinnedUntilTheLastKeyOfAChordIsReleased()
   {
      player.apply(new Key(0), PRESS);
      player.apply(new Key(4), PRESS);
      player.apply(new Key(0), RELEASE);
      player.apply(new Key(4), RELEASE);

      assertEquals(List.of("pin", "start 60 100", "start 64 100", "stop 60 0", "stop 64 0", "unpin"), notes);
   }

   @Test
   void restartsAKeyWhoseReleaseWasLost()
   {
      // UDP なので 0.0 が届かないことがある。同じ鍵がまた押されたら、前の音を止めてから鳴らし直す。
      player.apply(new Key(2), PRESS);
      player.apply(new Key(2), PRESS);

      assertEquals(List.of("pin", "start 62 100", "stop 62 0", "start 62 100"), notes);
   }

   @Test
   void stopsThePitchThatWasStartedAfterAnOctaveShift()
   {
      player.apply(new Key(0), PRESS);
      player.apply(new Octave(Shift.UP), PRESS);
      player.apply(new Key(0), RELEASE);

      assertEquals(List.of("pin", "start 60 100", "stop 60 0", "unpin"), notes);
   }

   @Test
   void ignoresAReleaseWithoutPress()
   {
      player.apply(new Key(3), RELEASE);

      assertEquals(List.of(), notes);
   }

   @Test
   void releasesEveryHeldNoteAndTheTrack()
   {
      // レイアウトを開き直したとき(/sync)と、拡張が止まるときに呼ぶ。
      player.apply(new Key(0), PRESS);
      player.apply(new Key(7), PRESS);
      notes.clear();

      player.releaseAll();
      player.releaseAll();

      assertEquals(List.of("stop 60 0", "stop 67 0", "unpin"), notes);
   }

   @Test
   void sendsTheRangeWhenObservedAndWhenAnOctaveButtonMovesIt()
   {
      player.apply(new Octave(Shift.UP), PRESS); // 送り先がまだないので送らない(落ちない)
      player.observe(feedback);
      player.apply(new Octave(Shift.UP), RELEASE); // 離したときの 0.0 では動かない
      player.apply(new Octave(Shift.DOWN), PRESS);

      assertEquals(List.of("/keyboard/range C4–C6", "/keyboard/range C3–C5"), sent);
   }

   @Test
   void sendsNothingWhenTheRangeIsAtItsEnd()
   {
      player.observe(feedback);
      for (int i = 0; i < 4; i++)
         player.apply(new Octave(Shift.UP), PRESS);

      assertEquals(List.of("/keyboard/range C3–C5", "/keyboard/range C4–C6", "/keyboard/range C5–C7",
         "/keyboard/range C6–C8"), sent);
   }
}
