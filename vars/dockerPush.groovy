def call(Map config = [:]) {
    def images = config.images ?: []
    def credentialsId = config.credentialsId ?: 'docker-cred'
    
    if (images.isEmpty()) {
        error "Docker Push Error: 'images' list is empty. Please provide images."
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
            echo "Validating Docker Hub username: ${DOCKER_USER}..."
            if [ -z "${DOCKER_USER}" ]; then
                echo "ERROR: Docker Hub username is empty."
                exit 1
            fi

            echo "Logging in to Docker Hub as ${DOCKER_USER}..."
            echo "${DOCKER_PASS}" | docker login -u "${DOCKER_USER}" --password-stdin
        '''


        images.each { img ->
            def name = img.name
            def tag = img.tag ?: 'latest'
            
            echo "Tagging and Pushing Image: ${name}:${tag}..."
            

            sh """
                set -e
                docker tag ${name}:${tag} "\${DOCKER_USER}/${name}:${tag}"
                docker push "\${DOCKER_USER}/${name}:${tag}"
                
                docker tag ${name}:${tag} "\${DOCKER_USER}/${name}:latest"
                docker push "\${DOCKER_USER}/${name}:latest"
            """
        }
        

        sh '''
            echo "Cleaning up Docker login..."
            docker logout || true
        '''
    }
}
