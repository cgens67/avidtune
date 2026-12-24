package com.cgens67.avidtune.ui.screens.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.PathParser
import com.google.material.color.hct.Hct
import com.google.material.color.palettes.TonalPalette
import com.google.material.color.scheme.SchemeMonochrome
import com.google.material.color.scheme.SchemeNeutral
import com.google.material.color.scheme.SchemeTonalSpot

internal const val BAMBOO_DOG_VIEWBOX_WIDTH = 888f
internal const val BAMBOO_DOG_VIEWBOX_HEIGHT = 560f

private enum class BambooToken {
    P38, P44, P50, P62, P66, P92,
    S6, S8, S10, S15, S18, S20, S28, S30, S38, S40, S42, S48, S50, S60, S70, S90,
    T90, T95,
    N8, N80,
    NV40, NV68,
}

private sealed interface BambooSvgLayer {
    val path: Path

    data class TokenFill(
        override val path: Path,
        val token: BambooToken,
        val alpha: Float = 1f,
    ) : BambooSvgLayer

    data class FixedFill(
        override val path: Path,
        val color: Color,
        val alpha: Float = 1f,
    ) : BambooSvgLayer

    data class TokenStroke(
        override val path: Path,
        val token: BambooToken,
        val strokeWidth: Float,
        val cap: StrokeCap = StrokeCap.Butt,
        val alpha: Float = 1f,
    ) : BambooSvgLayer
}

private data class NightCircle(
    val cx: Float,
    val cy: Float,
    val r: Float,
    val alpha: Float = 1f,
)

private data class BambooDogTonalColors(
    val p38: Color,
    val p44: Color,
    val p50: Color,
    val p62: Color,
    val p66: Color,
    val p92: Color,
    val s6: Color,
    val s8: Color,
    val s10: Color,
    val s15: Color,
    val s18: Color,
    val s20: Color,
    val s28: Color,
    val s30: Color,
    val s38: Color,
    val s40: Color,
    val s42: Color,
    val s48: Color,
    val s50: Color,
    val s60: Color,
    val s70: Color,
    val s90: Color,
    val t90: Color,
    val t95: Color,
    val n8: Color,
    val n80: Color,
    val nv40: Color,
    val nv68: Color,
) {
    fun resolve(token: BambooToken): Color = when (token) {
        BambooToken.P38 -> p38
        BambooToken.P44 -> p44
        BambooToken.P50 -> p50
        BambooToken.P62 -> p62
        BambooToken.P66 -> p66
        BambooToken.P92 -> p92
        BambooToken.S6 -> s6
        BambooToken.S8 -> s8
        BambooToken.S10 -> s10
        BambooToken.S15 -> s15
        BambooToken.S18 -> s18
        BambooToken.S20 -> s20
        BambooToken.S28 -> s28
        BambooToken.S30 -> s30
        BambooToken.S38 -> s38
        BambooToken.S40 -> s40
        BambooToken.S42 -> s42
        BambooToken.S48 -> s48
        BambooToken.S50 -> s50
        BambooToken.S60 -> s60
        BambooToken.S70 -> s70
        BambooToken.S90 -> s90
        BambooToken.T90 -> t90
        BambooToken.T95 -> t95
        BambooToken.N8 -> n8
        BambooToken.N80 -> n80
        BambooToken.NV40 -> nv40
        BambooToken.NV68 -> nv68
    }
}

private fun parseSvgPath(d: String): Path = PathParser().parsePathString(d).toPath()

private val SkinColor = Color(0xFFA0616A)
private val CharcoalColor = Color(0xFF2F2E41)
private val DogFurColor = Color(0xFFD99B5E)
private val DogShadeColor = Color(0xFFC4854C)
private val DogCreamColor = Color(0xFFF5E6D3)
private val DogTagGoldColor = Color(0xFFE8B339)

private val NightSkinColor = Color(0xFF9A6068)
private val NightHairColor = Color(0xFF252638)
private val NightDogFurColor = Color(0xFFC4864D)
private val NightDogShadeColor = Color(0xFF8A5B32)
private val NightDogCreamColor = Color(0xFFE0CEB9)
private val NightDogFeatureColor = Color(0xFF181924)
private val NightDogTagGoldColor = Color(0xFFF2C95C)
private val NightFireflyColor = Color(0xFFFFE89E)

private val BambooDogWalkLayers: List<BambooSvgLayer> by lazy {
    listOf(
        // Sun/Moon
        BambooSvgLayer.TokenFill(
            parseSvgPath("M455 100C507.467 100 550 142.533 550 195C550 247.467 507.467 290 455 290C402.533 290 360 247.467 360 195C360 142.533 402.533 100 455 100Z"),
            BambooToken.T90
        ),
        // Distant bamboo stalks & nodes
        BambooSvgLayer.TokenFill(parseSvgPath("M132 0H148L150 490H134L132 0Z"), BambooToken.S90),
        BambooSvgLayer.TokenFill(parseSvgPath("M131 118H149V122H131V118ZM132 238H150V242H132V238ZM133 356H151V360H133V356Z"), BambooToken.S70),
        BambooSvgLayer.TokenFill(parseSvgPath("M236 0H250L248 490H234L236 0Z"), BambooToken.S90),
        BambooSvgLayer.TokenFill(parseSvgPath("M234 94H251V98H234V94ZM233 212H250V216H233V212ZM233 332H250V336H233V332ZM233 438H249V442H233V438Z"), BambooToken.S70),
        BambooSvgLayer.TokenFill(parseSvgPath("M318 0H330L334 490H322L318 0Z"), BambooToken.S90),
        BambooSvgLayer.TokenFill(parseSvgPath("M318 142H332V146H318V142ZM320 264H334V268H320V264ZM321 388H335V392H321V388Z"), BambooToken.S70),
        BambooSvgLayer.TokenFill(parseSvgPath("M614 0H626L622 490H610L614 0Z"), BambooToken.S90),
        BambooSvgLayer.TokenFill(parseSvgPath("M612 108H626V112H612V108ZM610 228H624V232H610V228ZM609 350H623V354H609V350Z"), BambooToken.S70),
        BambooSvgLayer.TokenFill(parseSvgPath("M690 0H706L710 490H694L690 0Z"), BambooToken.S90),
        BambooSvgLayer.TokenFill(parseSvgPath("M691 154H709V158H691V154ZM692 276H710V280H692V276ZM693 398H711V402H693V398Z"), BambooToken.S70),
        // Midground bamboo stalks, nodes & leaves
        BambooSvgLayer.TokenFill(parseSvgPath("M168 0H184L188 490H170L168 0Z"), BambooToken.S60),
        BambooSvgLayer.TokenFill(parseSvgPath("M166 126H187V131H166V126ZM167 254H188V259H167V254ZM168 380H189V385H168V380Z"), BambooToken.S40),
        BambooSvgLayer.TokenFill(parseSvgPath("M184 128Q226 102 264 114Q228 122 184 128ZM184 128Q218 76 254 64Q226 98 184 128ZM168 254Q126 226 94 236Q130 246 168 254Z"), BambooToken.S60),
        BambooSvgLayer.TokenFill(parseSvgPath("M742 0H760L756 490H738L742 0Z"), BambooToken.S60),
        BambooSvgLayer.TokenFill(parseSvgPath("M739 116H762V121H739V116ZM738 242H761V247H738V242ZM737 372H760V377H737V372Z"), BambooToken.S40),
        BambooSvgLayer.TokenFill(parseSvgPath("M741 118Q698 92 664 106Q702 114 741 118ZM740 244Q702 214 672 222Q704 236 740 244Z"), BambooToken.S60),
        // Foreground bamboo stalks, nodes & primary leaves
        BambooSvgLayer.TokenFill(parseSvgPath("M56 0H80L84 490H58L56 0Z"), BambooToken.S40),
        BambooSvgLayer.TokenFill(parseSvgPath("M53 102H83V109H53V102ZM54 226H84V233H54V226ZM55 348H85V355H55V348ZM56 446H86V453H56V446Z"), BambooToken.S30),
        BambooSvgLayer.TokenFill(parseSvgPath("M80 105Q134 72 192 84Q138 98 80 105ZM80 105Q122 44 166 28Q134 72 80 105ZM82 229Q144 196 196 210Q142 222 82 229Z"), BambooToken.P50),
        BambooSvgLayer.TokenFill(parseSvgPath("M812 0H836L832 490H808L812 0Z"), BambooToken.S40),
        BambooSvgLayer.TokenFill(parseSvgPath("M809 98H839V105H809V98ZM807 224H837V231H807V224ZM806 350H836V357H806V350ZM805 446H835V453H805V446Z"), BambooToken.S30),
        BambooSvgLayer.TokenFill(parseSvgPath("M811 101Q752 68 696 82Q754 94 811 101ZM811 101Q766 36 720 22Q756 68 811 101ZM809 227Q746 194 694 208Q750 220 809 227Z"), BambooToken.P50),
        // Top corner leaf clusters
        BambooSvgLayer.TokenFill(parseSvgPath("M24 0Q104 68 188 54Q138 82 68 64Q122 108 186 116Q118 122 52 86L0 52V0H24Z"), BambooToken.S40, alpha = 0.88f),
        BambooSvgLayer.TokenFill(parseSvgPath("M864 0Q784 68 700 54Q750 82 820 64Q766 108 702 116Q770 122 836 86L888 52V0H864Z"), BambooToken.S40, alpha = 0.88f),
        // Ground & shadows
        BambooSvgLayer.TokenFill(parseSvgPath("M1.2 488.8H886.8C887.463 488.8 888 489.337 888 490C888 490.663 887.463 491.2 886.8 491.2H1.2C0.537258 491.2 0 490.663 0 490C0 489.337 0.537258 488.8 1.2 488.8Z"), BambooToken.N80),
        BambooSvgLayer.FixedFill(parseSvgPath("M398 486C434.451 486 464 488.239 464 491C464 493.761 434.451 496 398 496C361.549 496 332 493.761 332 491C332 488.239 361.549 486 398 486Z"), Color.Black, alpha = 0.14f),
        BambooSvgLayer.FixedFill(parseSvgPath("M551 486.5C578.614 486.5 601 488.515 601 491C601 493.485 578.614 495.5 551 495.5C523.386 495.5 501 493.485 501 491C501 488.515 523.386 486.5 551 486.5Z"), Color.Black, alpha = 0.14f),
        // Person
        BambooSvgLayer.TokenFill(parseSvgPath("M380 302L364 334L356 360L368 364L378 338L386 312L380 302Z"), BambooToken.S50),
        BambooSvgLayer.FixedFill(parseSvgPath("M356 360L352 374C351.6 376.5 353 379 355.5 379.5C358 380 360.5 378.8 361.5 376.5L368 364L356 360Z"), SkinColor),
        BambooSvgLayer.FixedFill(parseSvgPath("M342 466L356 472.5L350.5 486L336.5 480Z"), SkinColor),
        BambooSvgLayer.TokenFill(parseSvgPath("M337.2 475C340.5 478.6 346.8 481 352.8 481.2C357.8 482.4 361.5 485 360.8 488.2C360.2 490.8 356.5 492 351 490.5L330 484C327 483 326.5 479.8 328.5 477.4C330.5 475.2 334.2 474.4 337.2 475Z"), BambooToken.S50),
        BambooSvgLayer.TokenFill(parseSvgPath("M380 362L404 365L388 424L357 473L342 466L368 418L380 362Z"), BambooToken.S40),
        BambooSvgLayer.FixedFill(parseSvgPath("M380 362L404 365L388 424L357 473L342 466L368 418L380 362Z"), Color.Black, alpha = 0.18f),
        BambooSvgLayer.FixedFill(parseSvgPath("M432 471V482H446V469L432 471Z"), SkinColor),
        BambooSvgLayer.TokenFill(parseSvgPath("M430 478C429 479 428.5 481 428.5 484V489C428.5 490 429.5 490.5 431 490.5H459C462 490.5 463.5 488.5 463 486C462.5 483.5 459.5 482 455.5 480.8L446.5 477C443 480 435.5 480 431.5 477.5L430 478Z"), BambooToken.S50),
        BambooSvgLayer.TokenFill(parseSvgPath("M390 363L418 361L436 418L448 470L431 472L414 422L390 363Z"), BambooToken.S40),
        BambooSvgLayer.TokenFill(parseSvgPath("M398 282L416 287C421 290 424 297 424 306L422 365C422 369 419 371 415 371L379 370C375 370 373 367 373.5 363L380 300C382 290 389 282 398 282Z"), BambooToken.P50),
        BambooSvgLayer.FixedFill(parseSvgPath("M398 286L404 266L418 270L412 290L398 286Z"), SkinColor),
        BambooSvgLayer.FixedFill(parseSvgPath("M412 236C421.941 236 430 244.059 430 254C430 263.941 421.941 272 412 272C402.059 272 394 263.941 394 254C394 244.059 402.059 236 412 236Z"), SkinColor),
        BambooSvgLayer.FixedFill(parseSvgPath("M394 258C390 252 390 242 397 236C404 230 416 230 424 236C430 240 432 246 430 250C426 246 420 244 414 245C408 246 404 250 402 256C400 255 397 256 394 258Z"), CharcoalColor),
        BambooSvgLayer.TokenFill(parseSvgPath("M392 302C394 295 402 293 408 297L426 322L448 336L442 348L416 334C412 332 409 329 407 325L392 306Z"), BambooToken.S70),
        BambooSvgLayer.FixedFill(parseSvgPath("M446 336L458 338C460.8 338.5 462.5 341.2 462 344C461.5 346.8 458.8 348.5 456 348L442 348L446 336Z"), SkinColor),
        // Leash
        BambooSvgLayer.TokenStroke(parseSvgPath("M459 344Q502 392 568.5 417.5"), BambooToken.NV40, strokeWidth = 2.2f, cap = StrokeCap.Round),
        // Dog
        BambooSvgLayer.FixedFill(parseSvgPath("M524 433.5C506 432 495 422.5 495 410C495 404.5 499.75 401.5 505.1 401.6C510.5 401.75 516.5 405 519 412C520.5 416.2 517 419.5 513 418.2C509.5 417 507.5 414.5 507.5 412.5C505.5 419.5 513.5 428.5 527 431.5Z"), DogFurColor),
        BambooSvgLayer.FixedFill(parseSvgPath("M505.1 401.6C510.5 401.75 516.5 405 519 412C520.5 416.2 517 419.5 513 418.2C509.5 417 507.5 414.5 507.5 412.5C509 409 507.5 405 505.1 401.6Z"), DogCreamColor),
        BambooSvgLayer.FixedFill(parseSvgPath("M519 444C513 451 509 459 513 468L509 480C508 483.5 509.5 487 513 487.5L519 488C521.8 488 523.5 485.8 522.2 483.5C521 481.5 518.5 480.8 517 479.5L521 467C524 460 529 453 531 446Z"), DogShadeColor),
        BambooSvgLayer.FixedFill(parseSvgPath("M562 446L576 466L586 473C589 475 590 478.5 588 480.5C586.2 482.2 583 482.2 580.8 480.2L572 472L555 449Z"), DogShadeColor),
        BambooSvgLayer.FixedFill(parseSvgPath("M520 430C530 426 544 426 560 427C566 422 569 415 572 411L583.5 425C586.5 432 585.5 441 580 449C573 458 558 460 543 456C533 453 525 450 519 444C515 440 515 433 520 430Z"), DogFurColor),
        BambooSvgLayer.FixedFill(parseSvgPath("M564.5 457.4C558 458.5 550.5 458 543 456C548 453.5 556 452 563 452.5Z"), DogCreamColor),
        BambooSvgLayer.FixedFill(parseSvgPath("M526 438C520 446 520 458 527 466L530 483C530.5 486.5 533 490 536.5 490H544C547 490 548.5 487.5 546.5 485C545 483.2 541.5 482.8 539.5 481.5L537 464C541 457 544 449 542 441Z"), DogFurColor),
        BambooSvgLayer.FixedFill(parseSvgPath("M562 442C561 452 562 460 564 468L565 483C565.5 486.8 567.8 490 571 490H579C581.8 490 583 487.5 581.2 485.2C579.8 483.5 576.5 483 574.5 481.5L573 467C574.5 458 575 449 573.5 441Z"), DogFurColor),
        BambooSvgLayer.FixedFill(parseSvgPath("M583.5 425C586.5 432 585.5 441 580 449C577.8 451.8 575.5 454 573.8 455.2C574.5 447 574.4 439 573.8 433C575.8 428.5 578.5 425 581.5 423.8Z"), DogCreamColor),
        BambooSvgLayer.FixedFill(parseSvgPath("M581 401.5L584 390.5C584.5 388.6 587 388.6 587.7 390.3L591.2 400.5Z"), DogShadeColor),
        BambooSvgLayer.FixedFill(parseSvgPath("M568 416C567 407.5 572 398 581 397C587.5 396.2 592.5 398.5 595.5 403.5C598.5 404.2 603 405.5 606.8 407.2C609 408.2 609.2 411.4 607.5 413.8C605.8 416.2 602 417.8 596.5 418.8C591 420 586 422 581.5 423.5C576 424.5 569 421.5 568 416Z"), DogFurColor),
        BambooSvgLayer.FixedFill(parseSvgPath("M581.5 423.5C585 417.8 591.8 413.5 600 413.5L607.5 413.8C605.8 416.2 602 417.8 596.5 418.8C591 420 586 422 581.5 423.5Z"), DogCreamColor),
        BambooSvgLayer.FixedFill(parseSvgPath("M570 406.5L572 391C572.3 388.8 575.2 388.6 576 390.5L582 403.5Z"), DogFurColor),
        BambooSvgLayer.FixedFill(parseSvgPath("M573.5 403.5L574.3 394.5L579 402.5Z"), DogCreamColor),
        BambooSvgLayer.FixedFill(parseSvgPath("M604.2 407.2C606.2 406.9 608.4 408 608.4 410C608.4 411.7 606.6 412.6 604.8 411.7C603.4 411 603.1 408.7 604.2 407.2Z"), CharcoalColor),
        BambooSvgLayer.FixedFill(parseSvgPath("M588.5 405.7C589.494 405.7 590.3 406.506 590.3 407.5C590.3 408.494 589.494 409.3 588.5 409.3C587.506 409.3 586.7 408.494 586.7 407.5C586.7 406.506 587.506 405.7 588.5 405.7Z"), CharcoalColor),
        BambooSvgLayer.TokenStroke(parseSvgPath("M569 415.7C570.27 415.7 571.3 416.73 571.3 418C571.3 419.27 570.27 420.3 569 420.3C567.73 420.3 566.7 419.27 566.7 418C566.7 416.73 567.73 415.7 569 415.7Z"), BambooToken.NV40, strokeWidth = 1.5f),
        BambooSvgLayer.TokenFill(parseSvgPath("M568 420.5C568.5 419 570 418.2 571.6 419C575.5 421.2 579.6 423.1 583.5 424C585 424.4 585.5 426 584.8 427.2C584.1 428.3 582.7 428.7 581.4 428.3C577.2 427.2 572.9 425.2 568.8 422.9C567.8 422.3 567.6 421.4 568 420.5Z"), BambooToken.P50),
        BambooSvgLayer.TokenStroke(parseSvgPath("M582.8 428V430.2"), BambooToken.NV40, strokeWidth = 1.3f, cap = StrokeCap.Round),
        BambooSvgLayer.FixedFill(parseSvgPath("M582.8 429.7C584.346 429.7 585.6 430.954 585.6 432.5C585.6 434.046 584.346 435.3 582.8 435.3C581.254 435.3 580 434.046 580 432.5C580 430.954 581.254 429.7 582.8 429.7Z"), DogTagGoldColor),
        // Ground shoots & foreground foliage
        BambooSvgLayer.TokenFill(parseSvgPath("M98 490C98 490 98.6 476 112 477.5Z"), BambooToken.S40),
        BambooSvgLayer.TokenFill(parseSvgPath("M210 490C210 490 209.4 477 196 478.5Z"), BambooToken.S40),
        BambooSvgLayer.TokenFill(parseSvgPath("M652 490C652 490 652.6 476 666 477.5Z"), BambooToken.S40),
        BambooSvgLayer.TokenFill(parseSvgPath("M784 490C784 490 783.4 477 770 478.5Z"), BambooToken.S40),
        BambooSvgLayer.TokenFill(parseSvgPath("M254 516Q276 508 296 516Q276 522 254 516Z"), BambooToken.S60),
        BambooSvgLayer.TokenFill(parseSvgPath("M472 528Q492 521 510 528Q492 533 472 528Z"), BambooToken.P50),
        BambooSvgLayer.TokenFill(parseSvgPath("M626 518Q646 511 664 518Q646 523 626 518Z"), BambooToken.S90),
    )
}

// =========================================================================
// Palette-Aware Dark-Mode Bamboo Dog Walk Scene (888 x 560)
// =========================================================================

private val NightStarCircles: List<NightCircle> = listOf(
    NightCircle(206f, 84f, 1.8f, 0.7f),
    NightCircle(284f, 148f, 1.4f, 0.55f),
    NightCircle(356f, 68f, 2.1f, 0.8f),
    NightCircle(524f, 62f, 1.6f, 0.65f),
    NightCircle(578f, 126f, 1.9f, 0.75f),
    NightCircle(654f, 92f, 1.5f, 0.6f),
    NightCircle(722f, 176f, 1.4f, 0.5f),
)
private val NightStarPaths: List<Path> by lazy {
    listOf(
        parseSvgPath("M276 74L277.6 79.4L283 81L277.6 82.6L276 88L274.4 82.6L269 81L274.4 79.4L276 74Z"),
        parseSvgPath("M642 152L643.3 156.2L647.5 157.5L643.3 158.8L642 163L640.7 158.8L636.5 157.5L640.7 156.2L642 152Z"),
    )
}
private val NightStarPathAlphas = floatArrayOf(0.75f, 0.7f)

private val NightMoonHalos: List<NightCircle> = listOf(
    NightCircle(455f, 195f, 176f, 0.08f),
    NightCircle(455f, 195f, 122f, 0.16f),
)

private val NightBeforeGroundLineLayers: List<BambooSvgLayer> by lazy {
    listOf(
        // Glowing Moon & subtle crescent shadow
        BambooSvgLayer.TokenFill(
            parseSvgPath("M455 122C495.317 122 528 154.683 528 195C528 235.317 495.317 268 455 268C414.683 268 382 235.317 382 195C382 154.683 414.683 122 455 122Z"),
            BambooToken.T95
        ),
        BambooSvgLayer.TokenFill(
            parseSvgPath("M404 143A73 73 0 0 0 506 247A78 78 0 0 1 404 143Z"),
            BambooToken.S60,
            alpha = 0.16f
        ),
        // Distant Bamboo Culms
        BambooSvgLayer.TokenFill(parseSvgPath("M132 0H148L150 490H134L132 0Z"), BambooToken.S20),
        BambooSvgLayer.TokenFill(parseSvgPath("M131 118H149V122H131V118ZM132 238H150V242H132V238ZM133 356H151V360H133V356Z"), BambooToken.S28),
        BambooSvgLayer.TokenFill(parseSvgPath("M236 0H250L248 490H234L236 0Z"), BambooToken.S20),
        BambooSvgLayer.TokenFill(parseSvgPath("M234 94H251V98H234V94ZM233 212H250V216H233V212ZM233 332H250V336H233V332ZM233 438H249V442H233V438Z"), BambooToken.S28),
        BambooSvgLayer.TokenFill(parseSvgPath("M318 0H330L334 490H322L318 0Z"), BambooToken.S20),
        BambooSvgLayer.TokenFill(parseSvgPath("M318 142H332V146H318V142ZM320 264H334V268H320V264ZM321 388H335V392H321V388Z"), BambooToken.S28),
        BambooSvgLayer.TokenFill(parseSvgPath("M614 0H626L622 490H610L614 0Z"), BambooToken.S20),
        BambooSvgLayer.TokenFill(parseSvgPath("M612 108H626V112H612V108ZM610 228H624V232H610V228ZM609 350H623V354H609V350Z"), BambooToken.S28),
        BambooSvgLayer.TokenFill(parseSvgPath("M690 0H706L710 490H694L690 0Z"), BambooToken.S20),
        BambooSvgLayer.TokenFill(parseSvgPath("M691 154H709V158H691V154ZM692 276H710V280H692V276ZM693 398H711V402H693V398Z"), BambooToken.S28),
        // Midground Bamboo Culms (with subtle moonlit inner rim)
        BambooSvgLayer.TokenFill(parseSvgPath("M168 0H184L188 490H170L168 0Z"), BambooToken.S28),
        BambooSvgLayer.TokenFill(parseSvgPath("M181 0H184L188 490H185L181 0Z"), BambooToken.S48, alpha = 0.45f),
        BambooSvgLayer.TokenFill(parseSvgPath("M166 126H187V131H166V126ZM167 254H188V259H167V254ZM168 380H189V385H168V380Z"), BambooToken.S18),
        BambooSvgLayer.TokenFill(parseSvgPath("M184 128Q226 102 264 114Q228 122 184 128ZM184 128Q218 76 254 64Q226 98 184 128ZM168 254Q126 226 94 236Q130 246 168 254Z"), BambooToken.S28),
        BambooSvgLayer.TokenFill(parseSvgPath("M742 0H760L756 490H738L742 0Z"), BambooToken.S28),
        BambooSvgLayer.TokenFill(parseSvgPath("M742 0H745L741 490H738L742 0Z"), BambooToken.S48, alpha = 0.45f),
        BambooSvgLayer.TokenFill(parseSvgPath("M739 116H762V121H739V116ZM738 242H761V247H738V242ZM737 372H760V377H737V372Z"), BambooToken.S18),
        BambooSvgLayer.TokenFill(parseSvgPath("M741 118Q698 92 664 106Q702 114 741 118ZM740 244Q702 214 672 222Q704 236 740 244Z"), BambooToken.S28),
        // Foreground Hero Bamboo Culms
        BambooSvgLayer.TokenFill(parseSvgPath("M56 0H80L84 490H58L56 0Z"), BambooToken.S15),
        BambooSvgLayer.TokenFill(parseSvgPath("M77 0H80L84 490H81L77 0Z"), BambooToken.S38, alpha = 0.5f),
        BambooSvgLayer.TokenFill(parseSvgPath("M53 102H83V109H53V102ZM54 226H84V233H54V226ZM55 348H85V355H55V348ZM56 446H86V453H56V446Z"), BambooToken.S8),
        BambooSvgLayer.TokenFill(parseSvgPath("M80 105Q134 72 192 84Q138 98 80 105ZM80 105Q122 44 166 28Q134 72 80 105ZM82 229Q144 196 196 210Q142 222 82 229Z"), BambooToken.P44),
        BambooSvgLayer.TokenFill(parseSvgPath("M812 0H836L832 490H808L812 0Z"), BambooToken.S15),
        BambooSvgLayer.TokenFill(parseSvgPath("M812 0H815L811 490H808L812 0Z"), BambooToken.S38, alpha = 0.5f),
        BambooSvgLayer.TokenFill(parseSvgPath("M809 98H839V105H809V98ZM807 224H837V231H807V224ZM806 350H836V357H806V350ZM805 446H835V453H805V446Z"), BambooToken.S8),
        BambooSvgLayer.TokenFill(parseSvgPath("M811 101Q752 68 696 82Q754 94 811 101ZM811 101Q766 36 720 22Q756 68 811 101ZM809 227Q746 194 694 208Q750 220 809 227Z"), BambooToken.P44),
        // Upper Overhead Bamboo Leaf Sprays
        BambooSvgLayer.TokenFill(parseSvgPath("M24 0Q104 68 188 54Q138 82 68 64Q122 108 186 116Q118 122 52 86L0 52V0H24Z"), BambooToken.S10, alpha = 0.92f),
        BambooSvgLayer.TokenFill(parseSvgPath("M864 0Q784 68 700 54Q750 82 820 64Q766 108 702 116Q770 122 836 86L888 52V0H864Z"), BambooToken.S10, alpha = 0.92f),
    )
}

private val NightAfterGroundLineLayers: List<BambooSvgLayer> by lazy {
    listOf(
        // Shadows
        BambooSvgLayer.FixedFill(parseSvgPath("M398 486C434.451 486 464 488.239 464 491C464 493.761 434.451 496 398 496C361.549 496 332 493.761 332 491C332 488.239 361.549 486 398 486Z"), Color.Black, alpha = 0.34f),
        BambooSvgLayer.FixedFill(parseSvgPath("M551 486.5C578.614 486.5 601 488.515 601 491C601 493.485 578.614 495.5 551 495.5C523.386 495.5 501 493.485 501 491C501 488.515 523.386 486.5 551 486.5Z"), Color.Black, alpha = 0.34f),
        // Walker (Strolling Right Holding Leash)
        BambooSvgLayer.TokenFill(parseSvgPath("M380 302L364 334L356 360L368 364L378 338L386 312L380 302Z"), BambooToken.P38),
        BambooSvgLayer.FixedFill(parseSvgPath("M356 360L352 374C351.6 376.5 353 379 355.5 379.5C358 380 360.5 378.8 361.5 376.5L368 364L356 360Z"), NightSkinColor),
        BambooSvgLayer.FixedFill(parseSvgPath("M342 466L356 472.5L350.5 486L336.5 480Z"), NightSkinColor),
        BambooSvgLayer.TokenFill(parseSvgPath("M337.2 475C340.5 478.6 346.8 481 352.8 481.2C357.8 482.4 361.5 485 360.8 488.2C360.2 490.8 356.5 492 351 490.5L330 484C327 483 326.5 479.8 328.5 477.4C330.5 475.2 334.2 474.4 337.2 475Z"), BambooToken.S38),
        BambooSvgLayer.TokenFill(parseSvgPath("M380 362L404 365L388 424L357 473L342 466L368 418L380 362Z"), BambooToken.S30),
        BambooSvgLayer.FixedFill(parseSvgPath("M380 362L404 365L388 424L357 473L342 466L368 418L380 362Z"), Color.Black, alpha = 0.24f),
        BambooSvgLayer.FixedFill(parseSvgPath("M432 471V482H446V469L432 471Z"), NightSkinColor),
        BambooSvgLayer.TokenFill(parseSvgPath("M430 478C429 479 428.5 481 428.5 484V489C428.5 490 429.5 490.5 431 490.5H459C462 490.5 463.5 488.5 463 486C462.5 483.5 459.5 482 455.5 480.8L446.5 477C443 480 435.5 480 431.5 477.5L430 478Z"), BambooToken.S38),
        BambooSvgLayer.TokenFill(parseSvgPath("M390 363L418 361L436 418L448 470L431 472L414 422L390 363Z"), BambooToken.S30),
        BambooSvgLayer.TokenFill(parseSvgPath("M398 282L416 287C421 290 424 297 424 306L422 365C422 369 419 371 415 371L379 370C375 370 373 367 373.5 363L380 300C382 290 389 282 398 282Z"), BambooToken.P50),
        BambooSvgLayer.FixedFill(parseSvgPath("M398 286L404 266L418 270L412 290L398 286Z"), NightSkinColor),
        BambooSvgLayer.FixedFill(parseSvgPath("M412 236C421.941 236 430 244.059 430 254C430 263.941 421.941 272 412 272C402.059 272 394 263.941 394 254C394 244.059 402.059 236 412 236Z"), NightSkinColor),
        BambooSvgLayer.FixedFill(parseSvgPath("M394 258C390 252 390 242 397 236C404 230 416 230 424 236C430 240 432 246 430 250C426 246 420 244 414 245C408 246 404 250 402 256C400 255 397 256 394 258Z"), NightHairColor),
        BambooSvgLayer.TokenStroke(parseSvgPath("M408 231.6C414 231.2 420 233 424 236C429 239.5 431.4 244.8 430 249"), BambooToken.P92, strokeWidth = 1.6f, cap = StrokeCap.Round, alpha = 0.38f),
        // Front Arm Holding Leash
        BambooSvgLayer.TokenFill(parseSvgPath("M392 302C394 295 402 293 408 297L426 322L448 336L442 348L416 334C412 332 409 329 407 325L392 306Z"), BambooToken.P66),
        BambooSvgLayer.FixedFill(parseSvgPath("M446 336L458 338C460.8 338.5 462.5 341.2 462 344C461.5 346.8 458.8 348.5 456 348L442 348L446 336Z"), NightSkinColor),
        // Moonlit Leash
        BambooSvgLayer.TokenStroke(parseSvgPath("M459 344Q502 392 568.5 417.5"), BambooToken.NV68, strokeWidth = 2.2f, cap = StrokeCap.Round),
        // Trotting Dog (Moonlit Evening Fur Tones)
        BambooSvgLayer.FixedFill(parseSvgPath("M524 433.5C506 432 495 422.5 495 410C495 404.5 499.75 401.5 505.1 401.6C510.5 401.75 516.5 405 519 412C520.5 416.2 517 419.5 513 418.2C509.5 417 507.5 414.5 507.5 412.5C505.5 419.5 513.5 428.5 527 431.5Z"), NightDogFurColor),
        BambooSvgLayer.FixedFill(parseSvgPath("M505.1 401.6C510.5 401.75 516.5 405 519 412C520.5 416.2 517 419.5 513 418.2C509.5 417 507.5 414.5 507.5 412.5C509 409 507.5 405 505.1 401.6Z"), NightDogCreamColor),
        BambooSvgLayer.FixedFill(parseSvgPath("M519 444C513 451 509 459 513 468L509 480C508 483.5 509.5 487 513 487.5L519 488C521.8 488 523.5 485.8 522.2 483.5C521 481.5 518.5 480.8 517 479.5L521 467C524 460 529 453 531 446Z"), NightDogShadeColor),
        BambooSvgLayer.FixedFill(parseSvgPath("M562 446L576 466L586 473C589 475 590 478.5 588 480.5C586.2 482.2 583 482.2 580.8 480.2L572 472L555 449Z"), NightDogShadeColor),
        BambooSvgLayer.FixedFill(parseSvgPath("M520 430C530 426 544 426 560 427C566 422 569 415 572 411L583.5 425C586.5 432 585.5 441 580 449C573 458 558 460 543 456C533 453 525 450 519 444C515 440 515 433 520 430Z"), NightDogFurColor),
        BambooSvgLayer.FixedFill(parseSvgPath("M564.5 457.4C558 458.5 550.5 458 543 456C548 453.5 556 452 563 452.5Z"), NightDogCreamColor),
        BambooSvgLayer.FixedFill(parseSvgPath("M526 438C520 446 520 458 527 466L530 483C530.5 486.5 533 490 536.5 490H544C547 490 548.5 487.5 546.5 485C545 483.2 541.5 482.8 539.5 481.5L537 464C541 457 544 449 542 441Z"), NightDogFurColor),
        BambooSvgLayer.FixedFill(parseSvgPath("M562 442C561 452 562 460 564 468L565 483C565.5 486.8 567.8 490 571 490H579C581.8 490 583 487.5 581.2 485.2C579.8 483.5 576.5 483 574.5 481.5L573 467C574.5 458 575 449 573.5 441Z"), NightDogFurColor),
        BambooSvgLayer.FixedFill(parseSvgPath("M583.5 425C586.5 432 585.5 441 580 449C577.8 451.8 575.5 454 573.8 455.2C574.5 447 574.4 439 573.8 433C575.8 428.5 578.5 425 581.5 423.8Z"), NightDogCreamColor),
        BambooSvgLayer.FixedFill(parseSvgPath("M581 401.5L584 390.5C584.5 388.6 587 388.6 587.7 390.3L591.2 400.5Z"), NightDogShadeColor),
        BambooSvgLayer.FixedFill(parseSvgPath("M568 416C567 407.5 572 398 581 397C587.5 396.2 592.5 398.5 595.5 403.5C598.5 404.2 603 405.5 606.8 407.2C609 408.2 609.2 411.4 607.5 413.8C605.8 416.2 602 417.8 596.5 418.8C591 420 586 422 581.5 423.5C576 424.5 569 421.5 568 416Z"), NightDogFurColor),
        BambooSvgLayer.FixedFill(parseSvgPath("M581.5 423.5C585 417.8 591.8 413.5 600 413.5L607.5 413.8C605.8 416.2 602 417.8 596.5 418.8C591 420 586 422 581.5 423.5Z"), NightDogCreamColor),
        BambooSvgLayer.FixedFill(parseSvgPath("M570 406.5L572 391C572.3 388.8 575.2 388.6 576 390.5L582 403.5Z"), NightDogFurColor),
        BambooSvgLayer.FixedFill(parseSvgPath("M573.5 403.5L574.3 394.5L579 402.5Z"), NightDogCreamColor),
        BambooSvgLayer.FixedFill(parseSvgPath("M604.2 407.2C606.2 406.9 608.4 408 608.4 410C608.4 411.7 606.6 412.6 604.8 411.7C603.4 411 603.1 408.7 604.2 407.2Z"), NightDogFeatureColor),
        BambooSvgLayer.FixedFill(parseSvgPath("M588.5 405.7C589.494 405.7 590.3 406.506 590.3 407.5C590.3 408.494 589.494 409.3 588.5 409.3C587.506 409.3 586.7 408.494 586.7 407.5C586.7 406.506 587.506 405.7 588.5 405.7Z"), NightDogFeatureColor),
        // Collar, D-Ring & Glowing Gold Tag
        BambooSvgLayer.TokenStroke(parseSvgPath("M569 415.7C570.27 415.7 571.3 416.73 571.3 418C571.3 419.27 570.27 420.3 569 420.3C567.73 420.3 566.7 419.27 566.7 418C566.7 416.73 567.73 415.7 569 415.7Z"), BambooToken.NV68, strokeWidth = 1.5f),
        BambooSvgLayer.TokenFill(parseSvgPath("M568 420.5C568.5 419 570 418.2 571.6 419C575.5 421.2 579.6 423.1 583.5 424C585 424.4 585.5 426 584.8 427.2C584.1 428.3 582.7 428.7 581.4 428.3C577.2 427.2 572.9 425.2 568.8 422.9C567.8 422.3 567.6 421.4 568 420.5Z"), BambooToken.P50),
        BambooSvgLayer.TokenStroke(parseSvgPath("M582.8 428V430.2"), BambooToken.NV68, strokeWidth = 1.3f, cap = StrokeCap.Round),
        BambooSvgLayer.FixedFill(parseSvgPath("M582.8 429.7C584.346 429.7 585.6 430.954 585.6 432.5C585.6 434.046 584.346 435.3 582.8 435.3C581.254 435.3 580 434.046 580 432.5C580 430.954 581.254 429.7 582.8 429.7Z"), NightDogTagGoldColor),
        // Ground Grass Tufts
        BambooSvgLayer.TokenFill(parseSvgPath("M98 490C98 490 98.6 476 112 477.5Z"), BambooToken.S15),
        BambooSvgLayer.TokenFill(parseSvgPath("M210 490C210 490 209.4 477 196 478.5Z"), BambooToken.S15),
        BambooSvgLayer.TokenFill(parseSvgPath("M652 490C652 490 652.6 476 666 477.5Z"), BambooToken.S15),
        BambooSvgLayer.TokenFill(parseSvgPath("M784 490C784 490 783.4 477 770 478.5Z"), BambooToken.S15),
        // Fallen Bamboo Leaves Below Ground
        BambooSvgLayer.TokenFill(parseSvgPath("M254 516Q276 508 296 516Q276 522 254 516Z"), BambooToken.S38),
        BambooSvgLayer.TokenFill(parseSvgPath("M472 528Q492 521 510 528Q492 533 472 528Z"), BambooToken.P50),
        BambooSvgLayer.TokenFill(parseSvgPath("M626 518Q646 511 664 518Q646 523 626 518Z"), BambooToken.P62),
    )
}

private val NightFireflies: List<NightCircle> = listOf(
    NightCircle(268f, 304f, 9f, 0.2f),
    NightCircle(268f, 304f, 2.2f, 1f),
    NightCircle(338f, 376f, 8f, 0.22f),
    NightCircle(338f, 376f, 2f, 1f),
    NightCircle(498f, 286f, 10f, 0.22f),
    NightCircle(498f, 286f, 2.4f, 1f),
    NightCircle(562f, 344f, 8f, 0.2f),
    NightCircle(562f, 344f, 2f, 1f),
    NightCircle(662f, 278f, 9f, 0.22f),
    NightCircle(662f, 278f, 2.1f, 1f),
    NightCircle(722f, 384f, 7f, 0.18f),
    NightCircle(722f, 384f, 1.8f, 1f),
)

private fun DrawScope.drawLayer(layer: BambooSvgLayer, tonal: BambooDogTonalColors) {
    when (layer) {
        is BambooSvgLayer.TokenFill -> drawPath(
            path = layer.path,
            color = tonal.resolve(layer.token),
            alpha = layer.alpha,
        )
        is BambooSvgLayer.FixedFill -> drawPath(
            path = layer.path,
            color = layer.color,
            alpha = layer.alpha,
        )
        is BambooSvgLayer.TokenStroke -> drawPath(
            path = layer.path,
            color = tonal.resolve(layer.token),
            alpha = layer.alpha,
            style = Stroke(width = layer.strokeWidth, cap = layer.cap),
        )
    }
}

private fun DrawScope.drawDarkModeBambooDogScene(tonal: BambooDogTonalColors) {
    // Midnight Sky & Dark Ground Plane tinted by the selected palette
    val skyBrush = Brush.verticalGradient(
        colors = listOf(tonal.n8, tonal.s15),
        startY = 0f,
        endY = 490f,
    )
    drawRect(
        brush = skyBrush,
        topLeft = Offset.Zero,
        size = Size(BAMBOO_DOG_VIEWBOX_WIDTH, 490f),
    )
    drawRect(
        color = tonal.s6,
        topLeft = Offset(0f, 490f),
        size = Size(BAMBOO_DOG_VIEWBOX_WIDTH, 70f),
    )

    // Distant Twinkling Stars
    NightStarCircles.forEach { star ->
        drawCircle(
            color = tonal.t95,
            radius = star.r,
            center = Offset(star.cx, star.cy),
            alpha = star.alpha,
        )
    }
    NightStarPaths.forEachIndexed { idx, path ->
        drawPath(
            path = path,
            color = tonal.t95,
            alpha = NightStarPathAlphas[idx],
        )
    }

    // Soft Ambient Moon Halo
    NightMoonHalos.forEach { halo ->
        drawCircle(
            color = tonal.s40,
            radius = halo.r,
            center = Offset(halo.cx, halo.cy),
            alpha = halo.alpha,
        )
    }

    // Moon, Bamboo Culms, Leaves, Overhead Sprays
    NightBeforeGroundLineLayers.forEach { drawLayer(it, tonal) }

    // Softly Faded Ground Line
    val groundLineBrush = Brush.horizontalGradient(
        0.0f to Color.Transparent,
        0.14f to tonal.s42,
        0.86f to tonal.s42,
        1.0f to Color.Transparent,
        startX = 0f,
        endX = BAMBOO_DOG_VIEWBOX_WIDTH,
    )
    drawRect(
        brush = groundLineBrush,
        topLeft = Offset(0f, 488.8f),
        size = Size(BAMBOO_DOG_VIEWBOX_WIDTH, 2.4f),
    )

    // Shadows, Walker, Leash, Dog, Collar/Tag, Grass Tufts, Fallen Leaves
    NightAfterGroundLineLayers.forEach { drawLayer(it, tonal) }

    // Drifting Fireflies
    NightFireflies.forEach { ff ->
        drawCircle(
            color = NightFireflyColor,
            radius = ff.r,
            center = Offset(ff.cx, ff.cy),
            alpha = ff.alpha,
        )
    }
}

private fun deriveTonalColors(
    palette: ThemePalette,
    isDark: Boolean,
): BambooDogTonalColors {
    if (palette.id == "custom_seed") {
        val p = TonalPalette.fromInt(palette.primary.toArgb())
        val s = TonalPalette.fromInt(palette.secondary.toArgb())
        val t = TonalPalette.fromInt(palette.tertiary.toArgb())
        val n = TonalPalette.fromInt(palette.neutral.toArgb())
        return BambooDogTonalColors(
            p38 = Color(p.tone(38)),
            p44 = Color(p.tone(44)),
            p50 = Color(p.tone(50)),
            p62 = Color(p.tone(62)),
            p66 = Color(p.tone(66)),
            p92 = Color(p.tone(92)),
            s6 = Color(s.tone(6)),
            s8 = Color(s.tone(8)),
            s10 = Color(s.tone(10)),
            s15 = Color(s.tone(15)),
            s18 = Color(s.tone(18)),
            s20 = Color(s.tone(20)),
            s28 = Color(s.tone(28)),
            s30 = Color(s.tone(30)),
            s38 = Color(s.tone(38)),
            s40 = Color(s.tone(40)),
            s42 = Color(s.tone(42)),
            s48 = Color(s.tone(48)),
            s50 = Color(s.tone(50)),
            s60 = Color(s.tone(60)),
            s70 = Color(s.tone(70)),
            s90 = Color(s.tone(90)),
            t90 = Color(t.tone(90)),
            t95 = Color(t.tone(95)),
            n8 = Color(n.tone(8)),
            n80 = Color(n.tone(80)),
            nv40 = Color(n.tone(40)),
            nv68 = Color(n.tone(68)),
        )
    }

    val hct = Hct.fromInt(palette.primary.toArgb())
    val scheme = when {
        hct.chroma < 4.0 -> SchemeMonochrome(hct, isDark, 0.0)
        hct.chroma < 12.0 -> SchemeNeutral(hct, isDark, 0.0)
        else -> SchemeTonalSpot(hct, isDark, 0.0)
    }
    val p = scheme.primaryPalette
    val s = scheme.secondaryPalette
    val t = scheme.tertiaryPalette
    val n = scheme.neutralPalette
    val nv = scheme.neutralVariantPalette

    return BambooDogTonalColors(
        p38 = Color(p.tone(38)),
        p44 = Color(p.tone(44)),
        p50 = Color(p.tone(50)),
        p62 = Color(p.tone(62)),
        p66 = Color(p.tone(66)),
        p92 = Color(p.tone(92)),
        s6 = Color(s.tone(6)),
        s8 = Color(s.tone(8)),
        s10 = Color(s.tone(10)),
        s15 = Color(s.tone(15)),
        s18 = Color(s.tone(18)),
        s20 = Color(s.tone(20)),
        s28 = Color(s.tone(28)),
        s30 = Color(s.tone(30)),
        s38 = Color(s.tone(38)),
        s40 = Color(s.tone(40)),
        s42 = Color(s.tone(42)),
        s48 = Color(s.tone(48)),
        s50 = Color(s.tone(50)),
        s60 = Color(s.tone(60)),
        s70 = Color(s.tone(70)),
        s90 = Color(s.tone(90)),
        t90 = Color(t.tone(90)),
        t95 = Color(t.tone(95)),
        n8 = Color(n.tone(8)),
        n80 = Color(n.tone(80)),
        nv40 = Color(nv.tone(40)),
        nv68 = Color(nv.tone(68)),
    )
}

@Composable
internal fun BambooDogWalkCanvas(
    palette: ThemePalette,
    isDark: Boolean,
    modifier: Modifier = Modifier,
) {
    val targetTonal = remember(palette, isDark) { deriveTonalColors(palette, isDark) }
    val animSpec = remember { tween<Color>(durationMillis = 500, easing = FastOutSlowInEasing) }

    val p38 by animateColorAsState(targetTonal.p38, animSpec, label = "bamboo_p38")
    val p44 by animateColorAsState(targetTonal.p44, animSpec, label = "bamboo_p44")
    val p50 by animateColorAsState(targetTonal.p50, animSpec, label = "bamboo_p50")
    val p62 by animateColorAsState(targetTonal.p62, animSpec, label = "bamboo_p62")
    val p66 by animateColorAsState(targetTonal.p66, animSpec, label = "bamboo_p66")
    val p92 by animateColorAsState(targetTonal.p92, animSpec, label = "bamboo_p92")
    val s6 by animateColorAsState(targetTonal.s6, animSpec, label = "bamboo_s6")
    val s8 by animateColorAsState(targetTonal.s8, animSpec, label = "bamboo_s8")
    val s10 by animateColorAsState(targetTonal.s10, animSpec, label = "bamboo_s10")
    val s15 by animateColorAsState(targetTonal.s15, animSpec, label = "bamboo_s15")
    val s18 by animateColorAsState(targetTonal.s18, animSpec, label = "bamboo_s18")
    val s20 by animateColorAsState(targetTonal.s20, animSpec, label = "bamboo_s20")
    val s28 by animateColorAsState(targetTonal.s28, animSpec, label = "bamboo_s28")
    val s30 by animateColorAsState(targetTonal.s30, animSpec, label = "bamboo_s30")
    val s38 by animateColorAsState(targetTonal.s38, animSpec, label = "bamboo_s38")
    val s40 by animateColorAsState(targetTonal.s40, animSpec, label = "bamboo_s40")
    val s42 by animateColorAsState(targetTonal.s42, animSpec, label = "bamboo_s42")
    val s48 by animateColorAsState(targetTonal.s48, animSpec, label = "bamboo_s48")
    val s50 by animateColorAsState(targetTonal.s50, animSpec, label = "bamboo_s50")
    val s60 by animateColorAsState(targetTonal.s60, animSpec, label = "bamboo_s60")
    val s70 by animateColorAsState(targetTonal.s70, animSpec, label = "bamboo_s70")
    val s90 by animateColorAsState(targetTonal.s90, animSpec, label = "bamboo_s90")
    val t90 by animateColorAsState(targetTonal.t90, animSpec, label = "bamboo_t90")
    val t95 by animateColorAsState(targetTonal.t95, animSpec, label = "bamboo_t95")
    val n8 by animateColorAsState(targetTonal.n8, animSpec, label = "bamboo_n8")
    val n80 by animateColorAsState(targetTonal.n80, animSpec, label = "bamboo_n80")
    val nv40 by animateColorAsState(targetTonal.nv40, animSpec, label = "bamboo_nv40")
    val nv68 by animateColorAsState(targetTonal.nv68, animSpec, label = "bamboo_nv68")

    val tonal = BambooDogTonalColors(
        p38 = p38,
        p44 = p44,
        p50 = p50,
        p62 = p62,
        p66 = p66,
        p92 = p92,
        s6 = s6,
        s8 = s8,
        s10 = s10,
        s15 = s15,
        s18 = s18,
        s20 = s20,
        s28 = s28,
        s30 = s30,
        s38 = s38,
        s40 = s40,
        s42 = s42,
        s48 = s48,
        s50 = s50,
        s60 = s60,
        s70 = s70,
        s90 = s90,
        t90 = t90,
        t95 = t95,
        n8 = n8,
        n80 = n80,
        nv40 = nv40,
        nv68 = nv68,
    )

    Canvas(modifier = modifier) {
        val scale = maxOf(
            size.width / BAMBOO_DOG_VIEWBOX_WIDTH,
            size.height / BAMBOO_DOG_VIEWBOX_HEIGHT
        )
        val dx = (size.width - BAMBOO_DOG_VIEWBOX_WIDTH * scale) / 2f
        val dy = (size.height - BAMBOO_DOG_VIEWBOX_HEIGHT * scale) / 2f

        clipRect(0f, 0f, size.width, size.height) {
            withTransform({
                translate(left = dx, top = dy)
                scale(scaleX = scale, scaleY = scale, pivot = Offset.Zero)
            }) {
                if (isDark) {
                    drawDarkModeBambooDogScene(tonal)
                } else {
                    BambooDogWalkLayers.forEach { drawLayer(it, tonal) }
                }
            }
        }
    }
}
