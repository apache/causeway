# assumptions
#
# - github/apache-causeway-committers/causewaystuff/
# - github/apache/causeway/main                          # main worktree
#
# prereqs:
#
# - build causeway itself
#   # mvn clean install after the contributor guide bootstrap
#
# - build causewaystuff
#   # pushd ../../../apache-causeway-committers/causewaystuff
#   # mvnd clean install
#   # popd
#
# - symlink
#
mkdir -p tooling/cli/target
ln -sF /Users/danhaywood/repos/github/apache-causeway-committers/causewaystuff/tooling/cli/target/causeway-tooling-cli-spring-boot.jar tooling/cli/target/causewaystuff-tooling-cli.jar
