def call(Map config = [:]) {
    script {
        // अगर यूजर ने reportName नहीं दिया है, तो डिफ़ॉल्ट रखें
        def reportName = config.reportName ?: "trivy-report.html"
        
        // 1. लाइब्रेरी रिसोर्सेज (HTML और YAML) को वर्कस्पेस में राइट करें
        try {
            def tplContent = libraryResource "org/dcube/trivy/html.tpl"
            writeFile file: "${WORKSPACE}/html.tpl", text: tplContent

            def trivyConfigContent = libraryResource "org/dcube/trivy/trivy.yml"
            writeFile file: "${WORKSPACE}/trivy.yml", text: trivyConfigContent
        } catch (Exception e) {
            echo "Warning: Could not find html.tpl or trivy.yml in resources folder. Falling back to basic scan."
        }

        // 2. अगर यूजर ने images की लिस्ट दी है, तो हर इमेज को स्कैन करें
        if (config.images) {
            config.images.each { img ->
                def name = img.name
                def tag = img.tag ?: 'latest'
                def imgReport = img.reportName ?: "${name}-${reportName}"
                
                echo "Scanning Image: ${name}:${tag}..."

                // Docker image को tar में सेव करें (क्योंकि आपके पुराने कोड में --input ${BUILD_NUMBER}.tar था)
                sh "docker save ${name}:${tag} -o ${name}.tar"
                
                // Trivy कमांड चलाएं
                def command = "trivy image --config ${WORKSPACE}/trivy.yml --template '@${WORKSPACE}/html.tpl' -o ${WORKSPACE}/${imgReport} --input ${WORKSPACE}/${name}.tar"
                
                def exitCode = sh(script: command, returnStatus: true)

                if (exitCode != 0) {
                    error "Trivy scan found vulnerabilities in ${name}:${tag}"
                } else {
                    echo "Trivy scan completed for ${name}:${tag} successfully."
                }
            }
        } 
        // 3. अगर यूजर ने सीधे imageName और imageTag दिया है (आपके पुराने कोड की तरह)
        else if (config.imageName) {
            def tag = config.imageTag ?: 'latest'
            echo "Scanning Image: ${config.imageName}:${tag}..."

            sh "docker save ${config.imageName}:${tag} -o ${config.imageName}.tar"
            
            def command = "trivy image --config ${WORKSPACE}/trivy.yml --template '@${WORKSPACE}/html.tpl' -o ${WORKSPACE}/${reportName} --input ${WORKSPACE}/${config.imageName}.tar"
            
            def exitCode = sh(script: command, returnStatus: true)

            if (exitCode != 0) {
                error "Trivy scan found vulnerabilities in ${config.imageName}:${tag}"
            } else {
                echo "Trivy scan completed successfully."
            }
        } else {
            error "Trivy Scan Error: Please provide 'images' list or 'imageName'."
        }
    }
}
