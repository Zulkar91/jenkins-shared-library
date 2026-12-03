def call(Map config = [:]) {
    script {
        // 1. टेम्पलेट लोड करें और डायनामिक वैल्यूज रिप्लेस करें
        def tplContent = libraryResource "org/dcube/notification/notify.tpl"

        def buildStatus = currentBuild.currentResult
        def statusColor = buildStatus == 'SUCCESS' ? 'green' : 'red'
        def headerColor = buildStatus == 'SUCCESS' ? '#28a745' : '#dc3545'

        tplContent = tplContent.replace('${BUILD_STATUS}', buildStatus)
                               .replace('${STATUS_COLOR}', statusColor)
                               .replace('${HEADER_COLOR}', headerColor)
                               // अगर आप टेम्पलेट में बिल्ड नंबर या जॉब का नाम भी दिखाना चाहें
                               .replace('${BUILD_NUMBER}', env.BUILD_NUMBER)
                               .replace('${JOB_NAME}', env.JOB_NAME)

        writeFile file: "${WORKSPACE}/notify.html", text: tplContent
    }

    // 2. ईमेल भेजें (अब इसमें अटैचमेंट का ऑप्शन भी जोड़ दिया है)
    emailext(
        subject: "${env.JOB_NAME} - Build #${env.BUILD_NUMBER} - ${currentBuild.currentResult}",
        body: readFile("${WORKSPACE}/notify.html"),
        to: config.recipient ?: error("Recipient is required"),
        mimeType: 'text/html',
        attachLog: config.attachLog ?: false,
        attachmentsPattern: config.attachmentsPattern ?: ''
    )
}
