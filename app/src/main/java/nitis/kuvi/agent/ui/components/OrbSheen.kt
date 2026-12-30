package nitis.kuvi.agent.ui.components

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas

private const val SHEEN_SHADER = """
uniform float2 iCenter;
uniform float iRadius;
uniform float iPhase;

half4 main(float2 p) {
    float2 q = (p - iCenter) / max(iRadius, 1.0);
    float d = length(q);
    float angle = atan(q.y, q.x);
    float rim = (1.0 - smoothstep(0.70, 1.0, d)) * smoothstep(0.45, 0.92, d);
    float wave = 0.55 + 0.45 * sin(angle * 3.0 + iPhase);
    float topLight = 1.0 - smoothstep(-0.85, 0.25, q.y);
    float alpha = rim * wave * (0.35 + 0.65 * topLight) * 0.5;
    half a = half(alpha);
    return half4(a, a * 0.94, a * 0.88, a * 0.55);
}
"""

/**
 * Full-tier-only AGSL refraction sheen. The phase is driven by the orb animation,
 * and the shader is skipped when reduced motion is active.
 */
@Composable
fun OrbShaderSheen(
    isFullTier: Boolean,
    phase: Float,
    modifier: Modifier = Modifier,
) {
    if (!isFullTier || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    OrbShaderSheenApi33(phase = phase, modifier = modifier)
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun OrbShaderSheenApi33(
    phase: Float,
    modifier: Modifier = Modifier,
) {
    val shader = remember { android.graphics.RuntimeShader(SHEEN_SHADER) }
    val paint = remember {
        android.graphics.Paint().apply { isAntiAlias = true }
    }
    Canvas(modifier = modifier) {
        val radius = size.minDimension / 2f
        if (radius <= 0f) return@Canvas
        shader.setFloatUniform("iCenter", size.width / 2f, size.height / 2f)
        shader.setFloatUniform("iRadius", radius)
        shader.setFloatUniform("iPhase", phase)
        paint.shader = shader
        drawIntoCanvas { canvas ->
            canvas.nativeCanvas.drawCircle(size.width / 2f, size.height / 2f, radius, paint)
        }
    }
}
