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
        // 🚨 पूरा काम एक ही शेल स्क्रिप्ट में करें ताकि लॉगआउट बीच में न हो
        sh '''
            set -eu

            echo "Validating Docker Hub username: ${DOCKER_USER}..."
            if [ -z "${DOCKER_USER}" ]; then
                echo "ERROR: Docker Hub username is empty."
                exit 1
            fi

            echo "Logging in to Docker Hub..."
            echo "${DOCKER_PASS}" | docker login -u "${DOCKER_USER}" --password-stdin
            
            # trap अब स्क्रिप्ट के सबसे आखिर में चलेगा, जब सारे पुश हो जाएंगे
            trap 'docker logout >/dev/null 2>&1 || true' EXIT
            
            for IMAGE_NAME in "3t-backend" "3t-frontend"; do
                echo "Pushing ${IMAGE_NAME}:${IMAGE_TAG}..."
                
                docker tag ${IMAGE_NAME}:${IMAGE_TAG} "${DOCKER_USER}/${IMAGE_NAME}:${IMAGE_TAG}"
                docker push "${DOCKER_USER}/${IMAGE_NAME}:${IMAGE_TAG}"
                
                docker tag ${IMAGE_NAME}:${IMAGE_TAG} "${DOCKER_USER}/${IMAGE_NAME}:latest"
                docker push "${DOCKER_USER}/${IMAGE_NAME}:latest"
            done
            
            echo "All Docker images pushed successfully."
        '''
    }
}
