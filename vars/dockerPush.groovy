def call(Map config = [:]) {
    
    def images = config.images ?: []
    def credentialsId = config.credentialsId ?: 'docker-cred'
    
    if (images.isEmpty()) {
        error "Docker Push Error: 'images' list is empty. Please provide images to push."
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

            # Validate Docker Hub username
            if [ -z "${DOCKER_USER}" ]; then
                echo "ERROR: Docker Hub username is empty."
                exit 1
            fi

            case "${DOCKER_USER}" in
                *[!a-z0-9_.-]*)
                    echo "ERROR: Invalid Docker Hub username."
                    echo "Use your lowercase Docker Hub username, not your email."
                    exit 1
                    ;;
            esac

            echo "Docker Hub username validation passed."

            # Login
            echo "${DOCKER_PASS}" | docker login -u "${DOCKER_USER}" --password-stdin

            # Logout even if a later command fails
            trap 'docker logout >/dev/null 2>&1 || true' EXIT
        '''

     
        images.each { img ->
            def name = img.name
            def tag = img.tag ?: 'latest'
            
            echo "Tagging and Pushing Image: ${name}:${tag}..."
            
            sh """
                set -e
                
                # Tag with build tag
                docker tag ${name}:${tag} "\${DOCKER_USER}/${name}:${tag}"
                
                # Tag as latest
                docker tag ${name}:${tag} "\${DOCKER_USER}/${name}:latest"
                
                # Push build tag
                echo "Pushing \${DOCKER_USER}/${name}:${tag}..."
                docker push "\${DOCKER_USER}/${name}:${tag}"
                
                # Push latest tag
                echo "Pushing \${DOCKER_USER}/${name}:latest..."
                docker push "\${DOCKER_USER}/${name}:latest"
            """
        }
        
        echo "All Docker images pushed successfully."
    }
}
