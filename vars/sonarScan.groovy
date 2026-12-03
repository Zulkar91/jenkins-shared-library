def call(Map config = [:]) {
    // 1. सिर्फ जरुरी चीजों के लिए डिफ़ॉल्ट सेट करें
    def scannerName = config.scannerName ?: 'SonarScanner'
    def serverName  = config.sonarServer ?: 'MySonarQube'
    def sources     = config.sources     ?: '.'
    
    // 2. प्रोजेक्ट की डिटेल्स यूजर से ही लें (अगर नहीं दी हैं तो Jenkins का डिफ़ॉल्ट इस्तेमाल होगा)
    def projectKey  = config.projectKey
    def projectName = config.projectName
    
    // 3. अगर projectKey या projectName खाली हैं, तो स्कैनर खुद उन्हें पहचान लेगा (या बेहतर होगा कि यूजर इन्हें पास करे)
    echo "Starting SonarQube Analysis on source: ${sources} using Server: ${serverName}..."
    
    def sonarHome = tool(scannerName)
    
    // 4. कमांड को डायनामिक बनाएं
    def sonarArgs = "-Dsonar.sources=${sources} -Dsonar.sourceEncoding=UTF-8"
    
    if (projectKey) {
        sonarArgs += " -Dsonar.projectKey=${projectKey}"
    }
    if (projectName) {
        sonarArgs += " -Dsonar.projectName=${projectName}"
    }
    
    withSonarQubeEnv(serverName) {
        sh """
            ${sonarHome}/bin/sonar-scanner ${sonarArgs}
        """
    }
}
