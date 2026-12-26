"""`python -m unittest test_busy` from tools/studio."""
import os
import subprocess
import sys
import tempfile
import time
import unittest
from pathlib import Path
from unittest import mock

import studio


class BusyTest(unittest.TestCase):
    def setUp(self):
        folder = tempfile.TemporaryDirectory()
        self.addCleanup(folder.cleanup)
        self.work = Path(folder.name)
        for each in ("inbox", "out"):
            (self.work / each).mkdir()
        using = mock.patch.object(studio, "WORK", self.work)
        using.start()
        self.addCleanup(using.stop)

    def job(self, pid, sent=None):
        return f"{sent or time.time_ns():020}-{pid}-0000"

    def dead(self):
        gone = subprocess.Popen([sys.executable, "-c", ""])
        gone.wait()
        return gone.pid

    def test_a_job_whose_script_waits_is_busy(self):
        (self.work / "out" / self.job(os.getpid())).mkdir()
        self.assertTrue(studio.busy())

    def test_a_waiting_job_is_busy(self):
        (self.work / "inbox" / f"{self.job(os.getpid())}.json").write_text("{}")
        self.assertTrue(studio.busy())

    def test_a_finished_job_is_not(self):
        done = self.work / "out" / self.job(os.getpid())
        done.mkdir()
        (done / "result.json").write_text("{}")
        self.assertFalse(studio.busy())

    def test_a_job_whose_script_died_is_not(self):
        pid = self.dead()
        (self.work / "out" / self.job(pid)).mkdir()
        (self.work / "inbox" / f"{self.job(pid)}.json").write_text("{}")
        self.assertFalse(studio.busy())

    def test_a_reused_process_id_is_not_the_sender(self):
        (self.work / "out" / self.job(os.getpid(), sent=time.time_ns() - 10 * 24 * 3600 * 10**9)).mkdir()
        self.assertFalse(studio.busy())

    def test_being_told_to_quit_is_no_job(self):
        (self.work / "inbox/quit.json").write_text("{}")
        self.assertFalse(studio.busy())


if __name__ == "__main__":
    unittest.main()
