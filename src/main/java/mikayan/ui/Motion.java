package mikayan.ui;

import javafx.animation.Interpolator;
import javafx.animation.FadeTransition;
import javafx.animation.ParallelTransition;
import javafx.animation.ScaleTransition;
import javafx.scene.control.ButtonBase;
import javafx.util.Duration;

final class Motion {
    static final Interpolator EASE = Interpolator.SPLINE(0.1, 0.9, 0.2, 1.0);

    private Motion() {}

    static void button(ButtonBase button) {
        ScaleTransition scaleMotion = new ScaleTransition(Duration.millis(115), button);
        FadeTransition fade = new FadeTransition(Duration.millis(115), button);
        ParallelTransition motion = new ParallelTransition(scaleMotion, fade);
        motion.setInterpolator(EASE);
        Runnable animate = () -> {
            motion.stop();
            double scale = button.isPressed() ? 0.975 : button.isHover() ? 1.013 : 1;
            scaleMotion.setToX(scale);
            scaleMotion.setToY(scale);
            fade.setToValue(button.isPressed() ? 0.91 : 1);
            motion.play();
        };
        button.hoverProperty().addListener(obs -> animate.run());
        button.pressedProperty().addListener(obs -> animate.run());
    }
}
