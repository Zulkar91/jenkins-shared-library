def call(Map config = [:]) {
    // 1. कॉन्फ़िगरेशन से वैल्यूज लें
    def credentialsId = config.credentialsId ?: 'docker-cred'
    def keepCount     = config.keepCount ?: 3
    def images        = config.images ?: [] // जैसे: ['3t-backend', '3t-frontend']

    if (images.isEmpty()) {
        error "Docker Cleanup Error: 'images' list is empty. Please provide image names to cleanup."
    }

    withCredentials([
        usernamePassword(
            credentialsId: credentialsId,
            usernameVariable: 'DOCKER_USER',
            passwordVariable: 'DOCKER_PASS'
        )
    ]) {
        sh """
            set -eu

            echo "Cleaning up old local Docker images..."
            echo "Keeping the latest ${keepCount} numbered builds for: ${images.join(', ')}"

            DOCKER_USER="\${DOCKER_USER}"

            # लिस्ट में से हर इमेज के लिए क्लीनअप रन करें
            for IMAGE_NAME in ${images.join(' ')}; do
                echo "Cleaning up: \${DOCKER_USER}/\${IMAGE_NAME}"

                # 1. पुरानी टैग की गई इमेजेज को डिलीट करें (नंबर वाली टैग्स)
                docker images --format "{{.Repository}}:{{.Tag}}" \
                    | grep -F "\${DOCKER_USER}/\${IMAGE_NAME}:" \
                    | grep -E ':[0-9]+\$' \
                    | sort -t: -k2,2nr \
                    | tail -n +$(( ${keepCount} + 1 )) \
                    | xargs -r docker rmi -f || true

                # 2. local अनटैग्ड रेफरेंस (जो बिल्ड के वक्त बनी थीं) उन्हें डिलीट करें
                # जैसे: 3t-backend:12 (जो \${DOCKER_USER}/3t-backend:12 से अलग है)
                # हम उन्हें भी डिलीट कर सकते हैं ताकि स्पेस बचे
                # (यहाँ हम सीधे उन images को डिलीट करेंगे जो \${DOCKER_USER}/ के बिना हैं)
                docker images --format "{{.Repository}}:{{.Tag}}" \
                    | grep -E "^\${IMAGE_NAME}:[0-9]+\$" \
                    | xargs -r docker rmi -f || true
            done

            # 3. डैंगलिंग (dangling) इमेजेज साफ करें
            docker image prune -f

            echo "Docker cleanup completed."
        """
    }
}
