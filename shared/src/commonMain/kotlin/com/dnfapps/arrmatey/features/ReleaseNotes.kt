package com.dnfapps.arrmatey.features

import com.dnfapps.arrmatey.shared.*
import com.dnfapps.arrmatey.shared.MR

object ReleaseNotes {
    val updates =
        listOf(
            FeatureUpdate(
                buildCode = 1,
                version = "0.0.4",
                title = MR.strings.v1_title,
                androidContentFile = MR.files.release_0_0_4_txt,
            ),
            FeatureUpdate(
                buildCode = 2,
                version = "0.1.0",
                title = MR.strings.v2_title,
                androidContentFile = MR.files.release_0_1_0_txt,
            ),
            FeatureUpdate(
                buildCode = 3,
                version = "0.3.0",
                title = MR.strings.v3_title,
                androidContentFile = MR.files.release_0_3_0_txt,
            ),
            FeatureUpdate(
                buildCode = 4,
                version = "0.4.0",
                title = MR.strings.v4_title,
                androidContentFile = MR.files.release_0_4_0_txt,
                iosContentFile = MR.files.release_0_4_0_ios_txt,
            ),
            FeatureUpdate(
                buildCode = 5,
                version = "0.4.2",
                title = MR.strings.v5_title,
                androidContentFile = MR.files.release_0_4_2_txt,
            ),
            FeatureUpdate(
                buildCode = 8,
                version = "0.5.0",
                title = MR.strings.v6_title,
                androidContentFile = MR.files.release_0_5_0_txt,
            ),
            FeatureUpdate(
                buildCode = 9,
                version = "0.6.0",
                title = MR.strings.v7_title,
                androidContentFile = MR.files.release_0_6_0_txt,
            ),
            FeatureUpdate(
                buildCode = 10,
                version = "0.7.0",
                title = MR.strings.v8_title,
                androidContentFile = MR.files.release_0_7_0_txt,
            ),
            FeatureUpdate(
                buildCode = 11,
                version = "0.8.0",
                title = MR.strings.v9_title,
                androidContentFile = MR.files.release_0_8_0_txt,
            ),
            FeatureUpdate(
                buildCode = 12,
                version = "0.9.0",
                title = MR.strings.v10_title,
                androidContentFile = MR.files.release_0_9_0_txt,
            ),
            FeatureUpdate(
                buildCode = 13,
                version = "0.9.1",
                title = MR.strings.v11_title,
                androidContentFile = MR.files.release_0_9_1_txt,
            ),
            FeatureUpdate(
                buildCode = 14,
                version = "0.9.2",
                title = MR.strings.v12_title,
                androidContentFile = MR.files.release_0_9_2_txt,
            ),
            FeatureUpdate(
                buildCode = 15,
                version = "0.9.3",
                title = MR.strings.v13_title,
                androidContentFile = MR.files.release_0_9_3_txt,
            ),
            FeatureUpdate(
                buildCode = 16,
                version = "0.10.0",
                title = MR.strings.v14_title,
                androidContentFile = MR.files.release_0_10_0_txt,
            ),
            FeatureUpdate(
                buildCode = 17,
                version = "0.10.1",
                title = MR.strings.v15_title,
                androidContentFile = MR.files.release_0_10_1_txt,
            ),
            FeatureUpdate(
                buildCode = 18,
                version = "0.10.2",
                title = MR.strings.v16_title,
                androidContentFile = MR.files.release_0_10_2_txt,
            ),
            FeatureUpdate(
                buildCode = 19,
                version = "0.10.3",
                title = MR.strings.v17_title,
                androidContentFile = MR.files.release_0_10_3_txt,
            ),
            FeatureUpdate(
                buildCode = 20,
                version = "1.0.0",
                title = MR.strings.v18_title,
                androidContentFile = MR.files.release_1_0_0_txt,
            ),
            FeatureUpdate(
                buildCode = 21,
                version = "1.1.0",
                title = MR.strings.v19_title,
                androidContentFile = MR.files.release_1_1_0_txt,
            ),
            FeatureUpdate(
                buildCode = 22,
                version = "1.2.0",
                title = MR.strings.v20_title,
                androidContentFile = MR.files.release_1_2_0_txt,
            ),
            FeatureUpdate(
                buildCode = 23,
                version = "1.2.1",
                title = MR.strings.v21_title,
                androidContentFile = MR.files.release_1_2_1_txt,
            ),
            FeatureUpdate(
                buildCode = 24,
                version = "1.2.2",
                title = MR.strings.v22_title,
                androidContentFile = MR.files.release_1_2_2_txt,
            ),
            FeatureUpdate(
                buildCode = 25,
                version = "1.2.3",
                title = MR.strings.v23_title,
                androidContentFile = MR.files.release_1_2_3_txt,
                iosContentFile = MR.files.release_1_2_3_ios_txt,
            ),
            FeatureUpdate(
                buildCode = 26,
                version = "1.3.0",
                title = MR.strings.v24_title,
                androidContentFile = MR.files.release_1_3_0_txt,
            ),
        ).sortedByDescending { it.buildCode }

    val latestUpdate = updates.maxBy { it.buildCode }
}
