package dev.bitwigosc;

import com.bitwig.extension.controller.api.CursorTrack;

import dev.bitwigosc.KeyboardCommand.Key;
import dev.bitwigosc.KeyboardCommand.Octave;

/**
 * ページ 3 の鍵盤の音を、Bitwig で選んでいるトラックで鳴らす。音域と押している鍵は {@link Keyboard} が持つ。
 * 鳴りっぱなしにしないための決まり:
 * <ul>
 * <li>鍵を押している間はトラックを固定する(Bitwig で別のトラックを選んでも、止める音は鳴らしたトラックに届く)</li>
 * <li>離したときは、押したときに鳴らした音を止める(音域を変えたあとでも)</li>
 * <li>押したままの鍵がまた押されたら(UDP で 0.0 が届かなかった)、前の音を止めてから鳴らし直す</li>
 * <li>レイアウトを開き直したとき(/sync)と拡張が止まるときは、押したままの鍵をすべて離す</li>
 * </ul>
 * OSC の受信のスレッドと拡張のスレッドの両方から呼ばれるので、メソッドは synchronized にする。
 */
final class KeyboardPlayer
{
   /** 音を出す先。拡張では Bitwig のカーソルトラック({@link #notesOf})、テストでは記録するだけの偽物。 */
   interface Notes
   {
      void start(int pitch, int velocity);

      void stop(int pitch, int velocity);

      /** true で今のトラックに固定し、false で Bitwig の選択に付いていくのに戻す。 */
      void hold(boolean held);
   }

   /** 鍵盤の強さ(ベロシティ)は決まった値。テスト用の入力なので、強弱は付けない。 */
   static final int VELOCITY = 100;
   /** 離したときの強さ(リリースベロシティ)。 */
   private static final int RELEASE_VELOCITY = 0;

   private final Notes notes;
   private final Keyboard keyboard = new Keyboard();
   // observe() で入れる。それまでは表示を送らない。
   private Feedback feedback;

   KeyboardPlayer(final Notes notes)
   {
      this.notes = notes;
   }

   /** Bitwig の選択に付いていくカーソルトラックで鳴らす。init() の中で作ったものを渡す。 */
   static Notes notesOf(final CursorTrack track)
   {
      return new Notes()
      {
         @Override
         public void start(final int pitch, final int velocity)
         {
            track.startNote(pitch, velocity);
         }

         @Override
         public void stop(final int pitch, final int velocity)
         {
            track.stopNote(pitch, velocity);
         }

         @Override
         public void hold(final boolean held)
         {
            track.isPinned().set(held);
         }
      };
   }

   synchronized void apply(final KeyboardCommand command, final double value)
   {
      final boolean on = OscArgs.isOn(value);
      switch (command)
      {
         case Key k ->
         {
            if (on)
               press(k.index());
            else
               release(k.index());
         }
         // ボタンはモーメンタリで、離したときにも 0 を送ってくる。押したときだけ動かす。
         case Octave o ->
         {
            if (on && keyboard.shift(o.shift()) && feedback != null)
               feedback.keyboardRange(keyboard.rangeLabel());
         }
      }
   }

   private void press(final int key)
   {
      if (!keyboard.isHolding())
         notes.hold(true);
      keyboard.release(key).ifPresent(pitch -> notes.stop(pitch, RELEASE_VELOCITY));
      keyboard.press(key).ifPresent(pitch -> notes.start(pitch, VELOCITY));
   }

   private void release(final int key)
   {
      keyboard.release(key).ifPresent(pitch ->
      {
         notes.stop(pitch, RELEASE_VELOCITY);
         if (!keyboard.isHolding())
            notes.hold(false);
      });
   }

   /** 押したままの鍵をすべて止め、トラックの固定を外す。押していなければ何もしない。 */
   synchronized void releaseAll()
   {
      final int[] pitches = keyboard.releaseAll();
      for (final int pitch : pitches)
         notes.stop(pitch, RELEASE_VELOCITY);
      if (pitches.length > 0)
         notes.hold(false);
   }

   /** 送り先を覚え、今の音域を送る。init() の中で、送り先ができてから呼ぶ。 */
   synchronized void observe(final Feedback feedback)
   {
      this.feedback = feedback;
      sendAll(feedback);
   }

   synchronized void sendAll(final Feedback feedback)
   {
      feedback.keyboardRange(keyboard.rangeLabel());
   }
}
