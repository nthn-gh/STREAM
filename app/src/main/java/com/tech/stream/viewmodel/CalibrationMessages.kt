package com.tech.stream.viewmodel

import com.tech.stream.ml.BaselineCalibrator

/**
 * What the patient is told when calibration fails, chosen from what actually failed. English sentences, like
 * every sentence the counter and the view model produce: the screen translates them for display only;
 * nothing here decides whether calibration succeeds.
 */
internal object CalibrationMessages {
    const val ARM = "Can't see your arm. Keep your whole arm in the picture."
    const val HIPS = "Can't see your hips. Step back so your head to your hips are in the picture."
    const val HAND = "Hand not visible"
    const val STABLE = "Hold still"
}

internal fun calibrationFailureMessage(reason: BaselineCalibrator.FailureReason): String = when (reason) {
    BaselineCalibrator.FailureReason.ARM_NOT_VISIBLE -> CalibrationMessages.ARM
    BaselineCalibrator.FailureReason.HIP_NOT_VISIBLE -> CalibrationMessages.HIPS
    BaselineCalibrator.FailureReason.HAND_NOT_VISIBLE -> CalibrationMessages.HAND
    BaselineCalibrator.FailureReason.NOT_STABLE -> CalibrationMessages.STABLE
}
