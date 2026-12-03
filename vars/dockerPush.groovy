def call(Map config = [:]) {
    def images = config.images ?: []
    def credentialsId = config.credentialsId ?: 'docker-cred'
    
    if (images.isEmpty()) {
        error "Docker Push Error: 'images' list is empty."
    }

    withCredentials([
        usernamePassword(
            credentialsId: credentialsId,
            usernameVariable: 'DOCKER_USER',
            passwordVariable: 'DOCKER_PASS'
        )
    ]) {
        sh '''
            set -eu
            echo "Validating Docker Hub username..."
            if [ -z "${DOCKER_USER}" ]; then
                echo "ERROR: Docker Hub username is empty."
                exit 1
            fi

            echo "Logging in to Docker Hub as ${DOCKER_USER}..."
            echo "${DOCKER_PASS}" | docker login -u "${DOCKER_USER}" --password-stdin
            trap 'docker logout >/dev/null 2>&1 || true' EXIT
        '''

        // हर इमेज को टैग और पुश करें
        images.each { img ->
            def name = img.name
            def tag = img.tag ?: 'latest'
            
            echo "Pushing Image: ${name}:${tag}..."
            
            // यहाँ हमने \${DOCKER_USER} लिखा है ताकि Groovy इसे बदले नहीं
            sh """
                set -e
                
                echo "Tagging \${DOCKER_USER}/${name}:${tag}..."
                docker tag ${name}:${tag} "\${DOCKER_USER}/${name}:${tag}"
                docker tag ${name}:${tag} "\${DOCKER_USER}/${name}:latest"
                
                echo "Pushing \${DOCKER_USER}/${name}:${tag}..."
                docker push "\${DOCKER_USER}/${name}:${tag}"
                
                echo "Pushing \${DOCKER_USER}/${name}:latest..."
                docker push "\${DOCKER_USER}/${name}:latest"
            """
        }
        echo "All Docker images pushed successfully."
    }
}
