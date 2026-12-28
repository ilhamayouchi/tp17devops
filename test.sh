#!/usr/bin/env bash
set -euo pipefail
mkdir -p captures
k() { kubectl -n microservices-lab "$@"; }
ready() {
  k rollout status "deployment/$1-service" --timeout=300s
  for i in {1..60}; do
    count=$(k get endpointslice -l "kubernetes.io/service-name=$1-service" -o json | jq '[.items[].endpoints[]|select(.conditions.ready==true)]|length')
    if [[ "$count" == "$2" ]]; then break; fi
    sleep 1
  done
  test "$count" = "$2"
  sleep 3
  k get deployment "$1-service" -o json | jq -e --argjson count "$2" '.status.readyReplicas==$count and .status.updatedReplicas==$count'
}
api() { k exec temp-curl -- curl -fsS --max-time 10 "$@"; }
kubectl cluster-info
kubectl get nodes
kubectl apply -f k8s-manifests/config.yaml
kubectl apply -f k8s-manifests/
for s in user product order; do ready "$s" 2; done
k get pods,deployments,services -o wide
k run temp-curl --image=curlimages/curl:8.12.1 --restart=Never --command -- sleep 1200
k wait --for=condition=Ready pod/temp-curl --timeout=120s
api http://user-service:8081/users | jq .
api --retry 5 --retry-all-errors --retry-delay 1 http://product-service:8082/products | jq .
api http://order-service:8083/orders | jq .
api http://order-service:8083/orders --json '{"userId":1,"productId":1}' | jq -e 'select(.userId==1 and .productId==1)'
url="http://$(minikube ip):30081"
capture() {
  google-chrome --headless --no-sandbox --window-size=940,200 --screenshot="captures/$1.png" "$url/$2"
}
curl -fsS --retry 5 --retry-all-errors --retry-delay 1 "$url/users" | jq -e '.[0].id==1'
capture users users
for n in 4 1; do
  k scale deployment product-service --replicas="$n"
  ready product "$n"
  k get deployments
  api --retry 5 --retry-all-errors --retry-delay 1 http://product-service:8082/products | jq -e '.[0].id==1'
done
k logs -l app=user-service --prefix --tail=40 > captures/logs.txt
k get pods -l app=user-service -o name | sort > captures/avant.txt
old=$(head -1 captures/avant.txt)
k delete "$old" --wait=false
curl --retry 5 --retry-all-errors -fsS "$url/users" | jq .
k wait --for=delete "$old" --timeout=90s
ready user 2
k get pods -l app=user-service -o name | sort > captures/apres.txt
comm -13 captures/avant.txt captures/apres.txt | grep user-service
k describe deployment user-service > captures/deployment.txt
d=deployment/user-service
k set image "$d" user-service=ghcr.io/ilhamayouchi/tp17devops/user-service:1.1
while [[ $(k get "$d" -o jsonpath='{.status.updatedReplicas}:{.status.readyReplicas}:{.status.replicas}:{.status.observedGeneration}') != "2:2:2:$(k get "$d" -o jsonpath='{.metadata.generation}')" ]]; do
  sleep 2
  curl -fsS --retry 3 --retry-all-errors --retry-delay 1 --max-time 6 "$url/users" | jq -e '.[0].id==1'
  if (( SECONDS > 600 )); then exit 1; fi
done
ready user 2
sleep 3
curl -fsS --retry 5 --retry-all-errors --retry-delay 1 "$url/version" | jq -e '.version=="1.1"'
capture version version
code=$(curl -sS -o /dev/null -w '%{http_code}' "$url/demo/rollback")
echo "Simulation HTTP $code"
test "$code" = 500
k rollout undo "$d"
ready user 2
sleep 3
curl -fsS --retry 5 --retry-all-errors --retry-delay 1 "$url/demo/rollback" | jq -e 'select(.version=="1.0")'
capture rollback version
k rollout history "$d"
k get pods -l app=user-service -o jsonpath='{.items[*].spec.containers[*].image}'
echo
k get events --sort-by=.lastTimestamp > captures/events.txt
k delete pod temp-curl --wait=false


